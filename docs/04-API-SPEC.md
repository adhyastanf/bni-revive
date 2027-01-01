# 04 — API Spec

> Rule bisnis ada di `02-BUSINESS-RULES.md`. Tipe data di `03-DATA-MODEL-AND-TYPES.md`.
> Status implementasi per fitur ada di judul section (✅ / 🟡), sesuai kondisi source dan validation gate.

## Konvensi umum

- Prefix `/api`. JSON. Format tanggal/waktu seragam: `LocalDateTime` → `yyyy-MM-dd'T'HH:mm:ss` (tanpa pecahan detik), `LocalDate` → `yyyy-MM-dd`.
- Pagination: `page ≥ 0`, `1 ≤ size ≤ 100` (clamp). Response list = `Page<...>`.
- Error code:

| Code  | Dipakai untuk                                                                                                                                                          |
| ----- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `400` | Validasi payload, enum invalid, `notes` kosong saat `CANCELLED`, `followUpAt` masa lalu, `inactiveReason` kosong saat `CONTACTED` / `COMPLETED`, password < 8 karakter |
| `403` | Otorisasi: role tidak boleh, beda cabang, bukan miliknya                                                                                                               |
| `404` | Resource tidak ditemukan                                                                                                                                               |
| `409` | Transisi tidak valid, status terminal, follow-up aktif ganda, job sedang berjalan, `username` duplikat                                                               |

- `401` untuk token tidak ada / tidak valid, refresh token tidak valid, dan login gagal.
- Seluruh error memakai format seragam `{ status, message, errors?, path }`; `message` berisi pesan error yang aman ditampilkan ke pengguna, dan validasi menambahkan `errors: [{field, message}]`. Jangan memakai field `detail`. Error `500` selalu generik untuk klien.
- Gunakan `ResponseStatusException` untuk error bisnis. Spring Security `AuthenticationEntryPoint` / `AccessDeniedHandler` juga mengembalikan format yang sama.
- **Response tidak pernah memuat `passwordHash`.**
- `branchId` / `employeeId` / `merchantId` untuk otorisasi diambil dari token. Query param `branchId` hanya berlaku untuk ADMIN (OFFICER / SUPERVISOR dipaksa ke cabang token).

## Endpoint publik (tanpa token)

`POST /api/auth/login`, `POST /api/auth/merchant/login`, `POST /api/auth/refresh`, `POST /api/merchants/register`, `GET /actuator/health`.

## Matriks akses

| Endpoint                                                                              | ADMIN   | OFFICER                      | SUPERVISOR | MERCHANT          |
| ------------------------------------------------------------------------------------- | ------- | ---------------------------- | ---------- | ----------------- |
| `GET /api/merchants`, `GET /api/merchants/{id}`                                       | semua   | cabangnya                    | cabangnya  | ✕ (pakai portal)  |
| `GET /api/watchlist`, `/summary`                                                      | semua   | cabangnya                    | cabangnya  | ✕                 |
| `GET /api/reactivations`, `GET /api/merchants/{id}/reactivations`                     | semua   | cabangnya                    | cabangnya  | ✕                 |
| `POST /api/reactivations`                                                             | ✓       | ✓ (cabangnya, untuk dirinya) | ✕          | ✕                 |
| `PUT /api/reactivations/{id}`                                                         | ✓ semua | hanya miliknya               | ✕          | ✕                 |
| `GET /api/dashboard/**`                                                               | semua   | cabangnya                    | cabangnya  | ✕                 |
| `POST /api/jobs/dormancy-check`, `GET /api/jobs`, `GET /api/jobs/{id}`                | ✓       | ✕                            | ✕          | ✕                 |
| `GET /api/simulations/merchants/{id}/qris-code`, `POST /api/simulations/transactions` | ✓       | ✓                            | ✕          | ✓ (milik sendiri) |
| `/api/merchant-portal/**`                                                             | ✕       | ✕                            | ✕          | ✓ (milik sendiri) |
| `POST /api/merchants/register`                                                        | publik  | publik                       | publik     | publik            |
| Master data EMPLOYEE / ROLE / MERCHANT                                                | ✓       | ✕                            | ✕          | ✕                 |

Expression `@PreAuthorize`: `hasRole('ADMIN')`, `hasAnyRole('ADMIN','OFFICER')`, `hasAnyRole('ADMIN','OFFICER','SUPERVISOR')`, `hasRole('MERCHANT')`.

Cabang dan kepemilikan dicek di **service layer**: `merchant.branchId == user.branchId` (kecuali ADMIN) → `403`.

---

## F1 — Auth (🟡 source implemented; schema / acceptance validation pending)

| Method | Path                       | Keterangan                                                                                                      |
| ------ | -------------------------- | --------------------------------------------------------------------------------------------------------------- |
| `POST` | `/api/auth/login`          | Employee. Input `username` + `password`. Output JWT + `role` + `employeeId` + `branchId`                        |
| `POST` | `/api/auth/merchant/login` | Merchant. Input `username` + `password`. Output JWT (`merchantId` dari token)                                   |
| `POST` | `/api/auth/refresh`        | Body `{"refreshToken":"..."}`; keluarkan access token baru dan pertahankan refresh token yang belum kedaluwarsa |
| `GET`  | `/api/auth/me`             | Info user dari token (ada di versi dokumen sebelumnya, belum ada di update terbaru)                             |

- Validasi `is_active` + BCrypt (`BCryptPasswordEncoder`).
- Authentication context employee: `{ employeeId, username, role, branchId }`. Merchant: `{ merchantId, username, merchantCode }`.
- Token stateless (JWT). Secret dari env `APP_TOKEN_SECRET`. Login mengeluarkan access JWT dan refresh JWT dengan claim `purpose` berbeda; expiration access dari `APP_TOKEN_EXPIRATION_SECONDS` dan refresh dari `APP_TOKEN_REFRESH_EXPIRATION_SECONDS`.
- Refresh endpoint hanya menerima refresh-purpose JWT, membaca ulang akun/role/cabang dari DB, dan menolak akun nonaktif/hilang. API biasa hanya menerima access-purpose JWT. Refresh token tidak dirotasi atau disimpan; tidak dapat dicabut sebelum expiry.
- Token versi lama yang tidak memiliki claim `purpose` dianggap invalid dan user perlu login ulang setelah deploy.
- Respons token berisi `accessToken`, `refreshToken`, `tokenType`, `expiresAt` (access), `refreshTokenExpiresAt`, dan context akun. Login / refresh invalid → `401` dengan format error seragam (`status`, `message`, `path`).
- Catat setiap percobaan login (sukses / gagal) di structured log. Jangan log password.

## F2 — Merchant (✅)

| Method | Path                                                               | Keterangan                                                                  |
| ------ | ------------------------------------------------------------------ | --------------------------------------------------------------------------- |
| `GET`  | `/api/merchants?page=&size=&status=&branchId=&categoryId=&search=` | List paginated                                                              |
| `GET`  | `/api/merchants/{id}`                                              | Detail + histori transaksi terakhir + riwayat dormancy + follow-up terakhir |

- Filter otomatis by role: OFFICER / SUPERVISOR cabangnya (`branchId` dari token), ADMIN semua, MERCHANT tidak akses (detail miliknya via portal).
- Search: `merchant_name` / `merchant_code`, case-insensitive, `LIKE %...%`.
- Sort default: prioritas status (`CASE`, `DORMANT` dulu) lalu `last_success_transaction_at ASC NULLS LAST`.
- Query list: join `BRANCH` + `MERCHANT_CATEGORY`, DTO projection `Page<MerchantListProjection>` + `Pageable` + `countQuery`.
- `inactive_days` dihitung dari `last_success_transaction_at` (BR-02).
- Query agregasi CP1 dipertahankan untuk verifikasi BR-01, **bukan** untuk list.

## F3 — Jobs (✅)

| Method | Path                                     | Keterangan                                                                |
| ------ | ---------------------------------------- | ------------------------------------------------------------------------- |
| `POST` | `/api/jobs/dormancy-check`               | Trigger manual (`triggered_by=MANUAL`), ADMIN. `409` jika sedang berjalan |
| `GET`  | `/api/jobs?page=&size=&executionStatus=` | List `JOB_LOG`, ADMIN                                                     |
| `GET`  | `/api/jobs/{id}`                         | Detail job + `changeCount`, ADMIN                                         |

## F4 — Watchlist (✅)

| Method | Path                                                   | Keterangan                                                        |
| ------ | ------------------------------------------------------ | ----------------------------------------------------------------- |
| `GET`  | `/api/watchlist?page=&size=&followUpStatus=&branchId=` | Merchant `DORMANT` + info follow-up terakhir (search opsional)    |
| `GET`  | `/api/watchlist/summary`                               | Count per status follow-up (`byStatus`, key `ReactivationStatus`) |

- Filter role: OFFICER / SUPERVISOR cabang sendiri, ADMIN semua, MERCHANT tidak akses.
- Join ke `REACTIVATION` terbaru per merchant (subquery `MAX(reactivation_id)` + `cycle_number`).
- Tampil: merchant, cabang, `inactive_days`, `assigned_employee_id`, `follow_up_status`, `follow_up_at`.
- `followUpStatus` invalid → `400`. Default `COALESCE(r.status, 'PENDING')`.
- `inactive_days = COALESCE(dh.inactive_days, TRUNC(SYSDATE) - TRUNC(m.last_success_transaction_at))`.
- Urut default `inactive_days DESC`.

## F5 — Reactivation (🟡 source implemented; acceptance validation pending)

| Method | Path                                         | Keterangan                                                                              |
| ------ | -------------------------------------------- | --------------------------------------------------------------------------------------- |
| `POST` | `/api/reactivations`                         | "Ambil tugas", status awal `PENDING`. ADMIN / OFFICER                                   |
| `PUT`  | `/api/reactivations/{id}`                    | Update status / action / jadwal / `inactiveReason`. ADMIN semua, OFFICER hanya miliknya |
| `GET`  | `/api/merchants/{id}/reactivations`          | Riwayat follow-up merchant                                                              |
| `GET`  | `/api/reactivations?status=&branchId=&page=` | List untuk monitor supervisor                                                           |

Validasi `@Valid`:

- `merchantId` wajib dan ada (`404`).
- `inactiveReason` ∈ `InactiveReason`. `status` ∈ `ReactivationStatus` (6 nilai).
- `actionTaken` max length (`@Size`).
- `followUpAt` tidak masa lalu, di POST dan PUT (`400`).
- Transisi mengikuti BR-05; terminal → `409`.
- `CANCELLED` wajib `notes` (`400`). `CONTACTED` / `COMPLETED` wajib `inactiveReason` (`400`).
- `COMPLETED` → set `completed_at = now`.
- Duplikasi follow-up aktif → `409` (`existsByMerchant_MerchantIdAndStatusIn`, status aktif: `PENDING`, `CONTACTED`, `SCHEDULED`).
- Set `created_at` / `updated_at` di POST, `updated_at` di PUT.

Otorisasi (BR-06):

- POST: role ADMIN / OFFICER, merchant di cabang user (`403` jika beda), `employee_id` dari token (OFFICER hanya untuk dirinya, ADMIN bisa assign).
- PUT: cek record (`404`), cabang merchant (`403`), kepemilikan `reactivation.employee.employeeId == currentEmployee.employeeId` kecuali ADMIN (`403`).
- SUPERVISOR dan MERCHANT → `403` untuk POST / PUT.
- Update `MERCHANT.assigned_employee_id` jika null.

## F6 — Dashboard (✅)

| Method | Path                                 | Keterangan                                            |
| ------ | ------------------------------------ | ----------------------------------------------------- |
| `GET`  | `/api/dashboard/summary?branchId=`   | KPI utama                                             |
| `GET`  | `/api/dashboard/status-distribution` | Count per `MerchantStatus`                            |
| `GET`  | `/api/dashboard/dormant-by-branch`   | Count dormant per cabang (native query JOIN `BRANCH`) |
| `GET`  | `/api/dashboard/trend?months=6`      | Tren dormant vs reactivated per bulan                 |
| `GET`  | `/api/dashboard/job-status`          | `JOB_LOG` terakhir                                    |

- Filter role: OFFICER / SUPERVISOR cabang sendiri, ADMIN semua, MERCHANT tidak akses.
- Tren: `DORMANCY_HISTORY` (`current_status='DORMANT'`) per bulan vs `REACTIVATION` `COMPLETED` per bulan. Union month key (`TreeSet`), isi 0 jika tidak ada data.
- `countByStatus` → `Map<MerchantStatus, Long>` (`StatusCountProjection`).
- Cache ringan opsional. Dengan 1.250 data tidak wajib.

## F7 — Registrasi Merchant (🟡 source implemented; schema / acceptance validation pending)

| Method | Path                      | Keterangan                              |
| ------ | ------------------------- | --------------------------------------- |
| `POST` | `/api/merchants/register` | **Publik.** Registrasi mandiri merchant |

Payload: `merchantName` (wajib), `branchId`, `categoryId`, `address` (opsional), `phone` (opsional), `username`, `password` (min 8 karakter).

- `merchantCode` selalu di-generate sistem dari sequence `SEQ_MERCHANT_CODE` dengan format `MRC-000001`; field `merchantCode` tidak ada di request.
- `username` unik → `409` jika duplikat.
- `branchId` / `categoryId` harus valid.
- Password disimpan BCrypt hash.
- Nilai awal: `merchant_status=NEVER_ACTIVE`, `current_cycle_number=0`, `last_success_transaction_at=NULL`, `assigned_employee_id=NULL`, `created_at` / `updated_at=now`, `registered_at=now` (Asia/Jakarta), `is_active=true`.
- Response: data merchant (tanpa `password_hash`) + `merchantId`.

## F8 — Portal Merchant (🟡 source implemented; schema / acceptance validation pending)

Semua `hasRole('MERCHANT')`, `merchantId` dari token.

| Method | Path                                        | Keterangan                                |
| ------ | ------------------------------------------- | ----------------------------------------- |
| `GET`  | `/api/merchant-portal/profile`              | Profil merchant sendiri                   |
| `GET`  | `/api/merchant-portal/transactions`         | Riwayat transaksi sendiri                 |
| `GET`  | `/api/merchant-portal/qris-code`            | String QRIS simulasi (BR-10)              |
| `POST` | `/api/merchant-portal/simulate-transaction` | Simulasi transaksi untuk merchant sendiri |

- Tidak ada akses ke merchant lain, watchlist, dashboard, job log, follow-up.
- Semua akses dicatat (structured log).

## F9 — Simulasi Barcode & Transaksi (🟡 source implemented; acceptance validation pending)

| Method | Path                                        | Keterangan                                                                            |
| ------ | ------------------------------------------- | ------------------------------------------------------------------------------------- |
| `GET`  | `/api/simulations/merchants/{id}/qris-code` | String `QRIS-SIM-{merchantCode}-{random}`. ADMIN / OFFICER / MERCHANT (milik sendiri) |
| `POST` | `/api/simulations/transactions`             | Insert `QRIS_TRANSACTION`. ADMIN / OFFICER / MERCHANT (milik sendiri)                 |

Payload transaksi (field yang disebut BR-10; nama persis ikut implementasi): merchant, `transaction_amount`, `transaction_status` (`SUCCESS` / `FAILED`), `transaction_at` (opsional, default now).

- Hanya insert transaksi. **Tidak** mengubah `merchant_status` dan **tidak** mengubah `last_success_transaction_at` (itu tugas job, BR-03).
- Untuk melihat efek: jalankan `POST /api/jobs/dormancy-check` (ADMIN) atau tunggu scheduler.
- SUPERVISOR → `403`. MERCHANT untuk merchant lain → `403`.
