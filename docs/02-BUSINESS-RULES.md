# 02 — Business Rules (WAJIB DIIMPLEMENTASI)

Gunakan ID rule (BR-xx) di nama test, komentar, dan commit message supaya traceable.

---

## BR-01 — Klasifikasi Status Merchant

Basis: **hari sejak transaksi QRIS `SUCCESS` terakhir** = `MAX(transaction_at)` di `QRIS_TRANSACTION` dengan `transaction_status = 'SUCCESS'`.

| Status         | Kriteria (hari)                      | Tindak lanjut                        | Prioritas |
| -------------- | ------------------------------------ | ------------------------------------ | --------- |
| `ACTIVE`       | 0–29                                 | Monitoring normal                    | Rendah    |
| `AT_RISK`      | 30–59                                | Edukasi & pendekatan awal            | Sedang    |
| `INACTIVE`     | 60–89                                | Follow-up petugas                    | Tinggi    |
| `DORMANT`      | ≥ 90                                 | Program reaktivasi (masuk watchlist) | Tertinggi |
| `NEVER_ACTIVE` | Belum pernah ada transaksi `SUCCESS` | Pendampingan aktivasi pertama        | Tinggi    |

- Transaksi `FAILED` tidak dihitung sebagai aktivitas.
- Nilai disimpan persis seperti di atas (underscore). `Merchant.merchantStatus` **wajib** `@Enumerated(EnumType.STRING)`.

## BR-02 — Definisi "Hari Sejak Transaksi Terakhir"

- Punya transaksi `SUCCESS`: `hari = DATE(today Asia/Jakarta) - DATE(MAX(transaction_at))`.
- Tidak punya transaksi `SUCCESS` sama sekali: status `NEVER_ACTIVE` (tanpa rumus hari).
- Transaksi di masa depan (data dummy aneh) di-clamp ke 0 hari.
- Zona waktu `Asia/Jakarta` konsisten: satu bean `Clock` (`TimeConfig` → `DbClock`) mengambil waktu dari database (`CAST(SYSTIMESTAMP AS TIMESTAMP)`), lalu semua service memakai `LocalDateTime.now(clock)` dalam zona Asia/Jakarta. Prasyarat: timezone OS/container server Oracle = `Asia/Jakarta` (mengatur `SYSTIMESTAMP` & `SYSDATE`; `ALTER SYSTEM/SESSION SET TIME_ZONE` tidak mengubah keduanya). `spring.jackson.time-zone`, `hibernate.jdbc.time_zone`, serta JVM/container `TZ=Asia/Jakarta` + `-Duser.timezone=Asia/Jakarta` (Dockerfile & k8s) tetap dipertahankan.

Boundary test wajib: 29 / 30 / 59 / 60 / 89 / 90 hari, dan null transaksi.

## BR-03 — Daily Dormancy Checker

- Jalan 1x sehari, cron default `0 0 0 * * *` zona Asia/Jakarta, configurable per profile.
- **Idempoten:** run berkali-kali di hari yang sama tidak menghasilkan `DORMANCY_HISTORY` duplikat. Cek `!newStatus.equals(merchant.merchantStatus)` sebelum update + insert history.
- Setiap eksekusi **wajib** 1 baris `JOB_LOG`: `job_name`, `started_at`, `finished_at`, `execution_status` (`RUNNING` → `SUCCESS` / `FAILED`), `processed_count`, `error_count`, `error_message`, `duration_ms`, `triggered_by` (`SCHEDULER` / `MANUAL`), `created_at`.
- Setiap **perubahan status** dicatat di `DORMANCY_HISTORY`: `merchant_id`, `evaluated_at`, `last_transaction_at`, `inactive_days`, `previous_status`, `current_status`, `detection_source`, `job_log_id`, `created_at`.
  - `previous_status` boleh NULL (perubahan pertama).
  - `updated_at` boleh NULL. Tabel append-only, tidak pernah di-update.
  - Status tidak berubah → **tidak** buat baris history baru.
- `MERCHANT.last_success_transaction_at` di-update oleh proses pencatatan transaksi saat transaksi `SUCCESS` disimpan (denormalisasi performa, monotonik: timestamp lebih lama tidak menimpa yang lebih baru). Job hanya membaca nilai tersimpan tersebut untuk evaluasi status.
- **Locking:** `JOB_LOCK` row (PK `JOB_NAME`) + `PESSIMISTIC_WRITE` (`SELECT ... FOR UPDATE NOWAIT`, `lock.timeout=0`). Lock lepas otomatis saat commit / rollback, row tidak dihapus. Lock per merchant: `PESSIMISTIC_WRITE` timeout 3000 ms (`findByIdForUpdate`).
- **Exception:** `LockTimeoutException` / `PessimisticLockException` → `409 "Dormancy check sedang berjalan"`. Scheduler catch `ResponseStatusException` (skip, log warn) dan `Exception` (log error). **Jangan crash scheduler.**

Detail alur: `05-ARCHITECTURE-AND-CONFIG.md`.

## BR-04 — Watchlist

- Watchlist = merchant berstatus `DORMANT`. Boleh diperluas ke `INACTIVE` ("prioritas tinggi") hanya jika disepakati.
- Item memuat: merchant, cabang, `inactive_days`, petugas pembina (`MERCHANT.assigned_employee_id`), status follow-up terakhir, jadwal follow-up (`REACTIVATION.follow_up_at`).
- Default status follow-up: `PENDING`. Filter: `COALESCE(r.status, 'PENDING') = :followUpStatus`.
- Status follow-up = enum `ReactivationStatus` (6 nilai), **bukan** `MerchantStatus`. Summary `byStatus` di-key `ReactivationStatus` (atau `String` nama enum).
- Default urut: `inactive_days` DESC.
- Akses: ADMIN semua, OFFICER / SUPERVISOR cabang sendiri, MERCHANT tidak boleh.

## BR-05 — Follow-up / Reaktivasi

Tabel `REACTIVATION`: `merchant_id`, `employee_id`, `inactive_reason`, `action_taken`, `follow_up_at`, `status`, `completed_at`, `notes`, `created_at`, `updated_at`.

- Satu merchant boleh punya banyak riwayat, tapi hanya **satu follow-up aktif** (`PENDING`, `CONTACTED`, `SCHEDULED`) pada satu waktu. Duplikasi → `409`.
- `inactive_reason` = enum `InactiveReason` (7 nilai): `TUNAI`, `QRIS_BANK_LAIN`, `KENDALA_TEKNIS`, `KENDALA_SETTLEMENT`, `BELUM_PAHAM`, `USAHA_TUTUP`, `BELUM_PERNAH_TRANSAKSI`. `@Enumerated(STRING)`, check constraint DB `IN (...)`, nullable (opsional saat `PENDING`).
- Aturan otorisasi create / update: lihat **BR-06** (flow OFFICER).

### Status follow-up (6 nilai)

| Status      | Arti                              | Kapan                                                        |
| ----------- | --------------------------------- | ------------------------------------------------------------ |
| `PENDING`   | Belum ditindaklanjuti             | Default saat dibuat                                          |
| `CONTACTED` | Sudah dihubungi, menunggu respons | Petugas sudah kontak merchant                                |
| `SCHEDULED` | Follow-up lanjutan dijadwalkan    | Ada janji temu / jadwal                                      |
| `COMPLETED` | Berhasil reaktivasi               | Merchant kembali transaksi. Set `completed_at`               |
| `FAILED`    | Sudah dicoba, tetap tidak aktif   | Usaha tutup, pindah QRIS bank lain, menolak QRIS             |
| `CANCELLED` | Dibatalkan                        | Merchant aktif sendiri, data salah, petugas resign, duplikat |

### Aturan transisi

```
PENDING   -> CONTACTED | SCHEDULED | COMPLETED | FAILED | CANCELLED
CONTACTED -> SCHEDULED | COMPLETED | FAILED | CANCELLED
SCHEDULED -> COMPLETED | FAILED | CANCELLED
COMPLETED, FAILED, CANCELLED = terminal (ubah -> 409; buat record baru bila perlu)
```

### Validasi

| Kondisi                                                                                                  | Hasil |
| -------------------------------------------------------------------------------------------------------- | ----- |
| Transisi tidak valid / status terminal diubah                                                            | `409` |
| Follow-up aktif ganda untuk merchant yang sama                                                           | `409` |
| `CANCELLED` tanpa `notes`                                                                                | `400` |
| `followUpAt` di masa lalu (`@FutureOrPresent` atau cek manual, di POST & PUT)                            | `400` |
| `inactiveReason` kosong saat transisi ke `CONTACTED` / `COMPLETED` (keputusan desain, bukan mandate BRD) | `400` |
| `merchantId` tidak ada / `reactivation` tidak ada                                                        | `404` |
| Merchant beda cabang dengan user (non-ADMIN)                                                             | `403` |
| OFFICER update follow-up milik orang lain                                                                | `403` |
| SUPERVISOR / MERCHANT create atau update follow-up                                                       | `403` |

### Efek samping

- `COMPLETED` → set `completed_at = now`; merchant kembali dipantau job harian.
- `POST /api/reactivations` ("ambil tugas") → status awal `PENDING`; `employeeId` dari token; update `MERCHANT.assigned_employee_id` jika masih null.
- Log structured: `event=REACTIVATION_CREATED`, `merchant_id`, `employee_id`.

## BR-06 — RBAC + Branch-Level Authorization

**Prinsip:** _Role menentukan apa yang boleh dilakukan, Branch menentukan data mana yang boleh diakses._

### Role & tanggung jawab

| Role         | Tanggung jawab                                                                                                                                                                                                           |
| ------------ | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| `ADMIN`      | Full system administration: kelola master data & akun (EMPLOYEE / ROLE / MERCHANT), jalankan Daily Dormancy Checker manual, lihat `JOB_LOG`, lihat semua data (merchant, watchlist, dashboard, reaktivasi), konfigurasi  |
| `OFFICER`    | Branch operations: lihat merchant & watchlist **cabangnya**, buat follow-up reaktivasi, update follow-up **miliknya**, lihat dashboard cabangnya (read)                                                                  |
| `SUPERVISOR` | Branch monitoring: lihat semua merchant **cabangnya**, dashboard KPI **cabangnya**, watchlist prioritas **cabangnya**, pantau performa follow-up petugas di cabangnya. **Read + monitor, tidak buat / update follow-up** |
| `MERCHANT`   | Portal merchant (simulasi): registrasi, login, kelola profil, "keluarkan barcode" simulasi, lihat riwayat transaksi sendiri. Tidak akses data merchant lain                                                              |

### Matriks akses fitur per role

| Fitur                                    | ADMIN     | OFFICER               | SUPERVISOR     | MERCHANT          |
| ---------------------------------------- | --------- | --------------------- | -------------- | ----------------- |
| Login (employee)                         | ✓         | ✓                     | ✓              | —                 |
| Login (merchant)                         | —         | —                     | —              | ✓                 |
| Registrasi merchant                      | ✕         | ✕                     | ✕              | ✓ (publik)        |
| Master data (EMPLOYEE / ROLE / MERCHANT) | ✓         | ✕                     | ✕              | ✕                 |
| Daftar merchant                          | ✓ (semua) | Cabang sendiri        | Cabang sendiri | ✕                 |
| Detail merchant                          | ✓ (semua) | Cabang sendiri        | Cabang sendiri | Milik sendiri     |
| Watchlist                                | ✓ (semua) | Cabang sendiri        | Cabang sendiri | ✕                 |
| Create follow-up                         | ✓         | ✓                     | ✕              | ✕                 |
| Update follow-up                         | ✓ (semua) | **Hanya miliknya**    | ✕              | ✕                 |
| Dashboard KPI                            | ✓ (semua) | Cabang sendiri (read) | Cabang sendiri | ✕                 |
| Manual dormancy checker                  | ✓         | ✕                     | ✕              | ✕                 |
| Lihat `JOB_LOG`                          | ✓         | ✕                     | ✕              | ✕                 |
| Simulasi barcode                         | ✓         | ✓                     | ✕              | ✓ (milik sendiri) |
| Simulasi transaksi                       | ✓         | ✓                     | ✕              | ✓ (milik sendiri) |

### Relasi database RBAC

```
EMPLOYEE
--------
EMPLOYEE_ID     PK
BRANCH_ID       FK (nullable untuk ADMIN)
EMPLOYEE_CODE   UNIQUE, CHECK ^(ADM|OFF|SUP|EMP)-[0-9]{3}$
EMPLOYEE_NAME
USERNAME        UNIQUE
PASSWORD_HASH   (BCrypt)
ROLE_ID         FK
IS_ACTIVE
CREATED_AT, UPDATED_AT

ROLE
----
ROLE_ID         PK
ROLE_NAME       (ADMIN | OFFICER | SUPERVISOR)

MERCHANT (tambahan untuk portal merchant)
--------
MERCHANT_ID     PK
...
USERNAME        UNIQUE    (login merchant)
PASSWORD_HASH   (BCrypt)
IS_ACTIVE
```

- Satu employee satu role, satu branch (ADMIN boleh `branch_id` NULL = semua cabang).
- Satu merchant satu akun login (`username` + `password_hash`).
- Role via `@PreAuthorize`; branch & ownership divalidasi di **service layer**.
- Tidak ada tabel `PERMISSIONS`.

### Login flow (EMPLOYEE)

1. User kirim `username` + `password`.
2. Cari `EMPLOYEE` by `username`.
3. Validasi `is_active` + BCrypt password.
4. Ambil `ROLE` + `BRANCH`.
5. Buat Authentication Context: `{ employeeId, username, role, branchId }`.
6. Token (JWT) dikembalikan; role + branch dipakai untuk authorization request selanjutnya.

### Login flow (MERCHANT)

1. Merchant kirim `username` + `password`.
2. Cari `MERCHANT` by `username`.
3. Validasi `is_active` + BCrypt password.
4. Buat Authentication Context: `{ merchantId, username, merchantCode }`.
5. Token dikembalikan; merchant hanya bisa akses data miliknya (`merchantId` dari token).

### Branch-level authorization (service layer)

- **OFFICER / SUPERVISOR:** `branchId` **dari token** (bukan request) → query `WHERE branch_id = :branchId`; cek `merchant.branchId == currentEmployee.branchId` → `403` jika beda.
- **ADMIN:** `branchId` null = semua cabang (eksplisit, bukan "tanpa filter" yang tidak sengaja).
- **MERCHANT:** `merchantId` dari token → hanya data miliknya; akses merchant lain → `403`.

### Business rule create follow-up (OFFICER / ADMIN)

1. Validasi role OFFICER (atau ADMIN).
2. Validasi merchant di cabangnya (`403` jika beda).
3. Cek follow-up terbuka: `existsByMerchant_MerchantIdAndStatusIn(merchantId, [PENDING, CONTACTED, SCHEDULED])` → `409` jika ada.
4. Simpan follow-up (status awal `PENDING`, `employee_id` dari token).
5. Update `MERCHANT.assigned_employee_id` jika null.

### Business rule update follow-up (OFFICER / ADMIN)

1. Cek role OFFICER / ADMIN.
2. Cek record ada (`404`).
3. Cek cabang merchant (`403`).
4. Cek kepemilikan: `reactivation.employee.employeeId == currentEmployee.employeeId` (kecuali ADMIN) → `403`.
5. Transisi status BR-05 → `409` jika tidak diizinkan.
6. SUPERVISOR & MERCHANT tidak boleh update → `403`.

### Keputusan desain RBAC (ditetapkan)

- ADMIN **boleh** lihat dashboard KPI (semua cabang).
- OFFICER **hanya update follow-up miliknya sendiri** (bukan milik OFFICER lain di cabang yang sama).
- **ADMIN saja** yang kelola akun EMPLOYEE / ROLE / MERCHANT.
- Tidak pakai tabel `PERMISSIONS`: role via `EMPLOYEE.ROLE_ID` + Spring Security; branch & ownership di service layer.
- Semua percobaan login (sukses / gagal) dicatat (structured log, CP4).

## BR-07 — Dashboard Summary (KPI)

Minimal tampil:

- Total merchant dan jumlah per status (`ACTIVE`, `AT_RISK`, `INACTIVE`, `DORMANT`, `NEVER_ACTIVE`)
- Dormancy Rate, Reactivation Success Rate, Follow-up Completion Rate, (opsional) Cancellation Rate. Rumus di `01-BRD.md` (A7)
- Distribusi dormant per cabang
- Tren dormant vs reactivated (bulanan)
- Status job terakhir (`JOB_LOG` terbaru: `execution_status` + timestamp)

Akses: ADMIN semua cabang; OFFICER / SUPERVISOR cabang sendiri (read); MERCHANT tidak boleh.

Catatan implementasi: `statusCount` = `Map<MerchantStatus, Long>` (bukan `ReactivationStatus`). `rate()` 4 desimal `HALF_UP`, 0 jika denominator 0.

## BR-08 — Seed Data

- ±1.250 merchant: `ACTIVE` ~850, `AT_RISK` ~170, `INACTIVE` ~80, `DORMANT` ~120, `NEVER_ACTIVE` ~30.
- Tiap merchant punya cabang, kategori, dan (yang pernah transaksi) histori `SUCCESS` / `FAILED` yang konsisten dengan statusnya.
- `MERCHANT.created_at` wajib terisi. `last_success_transaction_at` konsisten dengan histori transaksi.
- **Seed akun:** `ROLE`, `EMPLOYEE` (ADMIN, OFFICER per cabang, SUPERVISOR per cabang), dan akun `MERCHANT` (`username` + `password_hash` BCrypt).
- `JOB_LOCK` di-seed sekali: `INSERT INTO JOB_LOCK (JOB_NAME, LOCKED_AT) VALUES ('DAILY_DORMANCY_CHECK', NULL)`.
- Status: **pending**.

## BR-09 — Non-Functional

| Aspek                           | Target                                                                                                                                                 |
| ------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------ |
| Availability (SLA simulasi CP6) | API ≥ 99% (lab), job success rate ≥ 95%                                                                                                                |
| Response time                   | List merchant < 1 detik untuk 1.250 data (dengan pagination)                                                                                           |
| Keamanan                        | Kredensial DB via env var / Secret, RBAC, branch-level authorization, validasi payload, **BCrypt password hashing**, JWT secret via `APP_TOKEN_SECRET` |
| Observability                   | `/actuator/health`, Micrometer / Prometheus, structured logging (timestamp, user, endpoint, `job_log_id`)                                              |
| Auditability                    | Semua perubahan status di `DORMANCY_HISTORY`, semua job di `JOB_LOG`, semua percobaan login dicatat                                                    |

**Endpoint publik:** `/api/auth/login`, `/api/auth/merchant/login`, `/api/merchants/register`, `/actuator/health`. Sisanya butuh token.

Config detail: `05-ARCHITECTURE-AND-CONFIG.md`.

## BR-10 — Simulasi Barcode & Transaksi QRIS (Lab)

- **Simulasi "merchant mengeluarkan barcode":** string QRIS simulasi `QRIS-SIM-{merchantCode}-{random}`. **Bukan QR generator sungguhan.**
- **Simulasi transaksi pembayaran:** insert `QRIS_TRANSACTION` dengan `transaction_status` `SUCCESS` / `FAILED`, `transaction_amount`, `transaction_at` (default now).
- **Bukan payment gateway:** tidak ada settlement, pemrosesan pembayaran, atau uang sungguhan.
- Transaksi `SUCCESS` memperbarui `MERCHANT.last_success_transaction_at` (jika `transaction_at` lebih baru) dalam transaksi yang sama dengan pencatatan transaksi → job dormancy berikutnya mengevaluasi kolom tersebut dan menghitung hari tidak aktif dan status (mis. `DORMANT` → `ACTIVE`).
- Transaksi `FAILED` tidak dihitung sebagai aktivitas (BR-01) dan tidak memperbarui `last_success_transaction_at`.
- Merchant tanpa transaksi `SUCCESS` memiliki `last_success_transaction_at = NULL`.
- Tujuan: mensimulasikan merchant kembali transaksi setelah reaktivasi.
- Akses: **ADMIN, OFFICER, MERCHANT (milik sendiri)**. SUPERVISOR tidak (read-only).
- Endpoint: `GET /api/simulations/merchants/{id}/qris-code`, `POST /api/simulations/transactions`.
- Setelah simulasi, job dormancy bisa dijalankan manual (`POST /api/jobs/dormancy-check`, ADMIN) untuk melihat efeknya, atau tunggu scheduler 00:00.

## BR-11 — Registrasi Merchant Baru

- Merchant mendaftar sendiri lewat endpoint **publik** `POST /api/merchants/register` (tanpa login).
- Payload: `merchantName`, `branchId`, `categoryId`, `address`, `phone`, `username`, `password`.
- `merchantCode` selalu di-generate sistem dari sequence `SEQ_MERCHANT_CODE` dengan format `MRC-000001` (tidak dapat diisi manual).
- Validasi:
  - `merchantCode` unik (dijamin sequence + constraint `UQ_MERCHANT_CODE`); `username` unik (di `MERCHANT`)
  - `branchId` & `categoryId` valid
  - `password` minimal 8 karakter (disimpan BCrypt hash)
  - `merchantName` wajib; `address` / `phone` opsional
- Nilai awal merchant baru:
  - `merchant_status = NEVER_ACTIVE`
  - `current_cycle_number = 0`
  - `last_success_transaction_at = NULL`
  - `assigned_employee_id = NULL`
  - `created_at` / `updated_at = now`
  - `registered_at = now` (Asia/Jakarta)
  - `is_active = true`
- Response: data merchant (tanpa `password_hash`) + `merchantId`.
- Setelah registrasi, merchant bisa login → portal → "keluarkan barcode" simulasi → simulasi transaksi (BR-10).
- Job dormancy: merchant baru tetap `NEVER_ACTIVE` sampai ada transaksi `SUCCESS` (BR-01 / BR-02).
- Akses: **publik** untuk registrasi; **MERCHANT** untuk login & portal.

## BR-12 — Portal Merchant (Simulasi)

- Merchant login via `username` + `password` (BCrypt) → token.
- Merchant hanya akses data **miliknya** (`merchantId` dari token):
  - `GET /api/merchant-portal/profile` → profil merchant
  - `GET /api/merchant-portal/transactions` → riwayat transaksi miliknya
  - `GET /api/merchant-portal/qris-code` → string QRIS simulasi (BR-10)
  - `POST /api/merchant-portal/simulate-transaction` → simulasi transaksi (BR-10) untuk `merchantId` sendiri
- Merchant **tidak** bisa akses data merchant lain, watchlist, dashboard, job log, atau follow-up.
- Semua akses merchant dicatat (structured log).
