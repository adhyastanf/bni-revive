# 06 — Roadmap, Open Issues, Prompt Task

> File ini hidup. Update setelah tiap fitur selesai atau tiap ambiguitas ketemu / terjawab.
> Urutan dan handoff fitur pending ada di [`07-IMPLEMENTATION-PHASES.md`](07-IMPLEMENTATION-PHASES.md). Mulai dari Fase 0 (migrasi skema auth); F1 menunggu schema gate itu.

## Status fitur

| Kode | Fitur                                                   | Status                                                   |
| ---- | ------------------------------------------------------- | -------------------------------------------------------- |
| F1   | Login RBAC (EMPLOYEE + MERCHANT, BCrypt + JWT)          | 🟡 implemented; schema and acceptance validation pending |
| F2   | Daftar & Detail Merchant                                | ✅                                                       |
| F3   | Daily Dormancy Checker + `JOB_LOG` + `DORMANCY_HISTORY` | ✅                                                       |
| F4   | Watchlist                                               | ✅                                                       |
| F5   | Follow-up Reaktivasi                                    | ✅                                                       |
| F6   | Dashboard Summary                                       | ✅                                                       |
| F7   | Registrasi Merchant Baru                                | 🟡 implemented; schema and acceptance validation pending |
| F8   | Portal Merchant (Simulasi)                              | 🟡 implemented; schema and acceptance validation pending |
| F9   | Simulasi Barcode & Transaksi (Lab)                      | 🟡 implemented; schema and acceptance validation pending |
| F10+ | Opsional                                                | setelah CP1–CP6 aman                                     |

## Pending (urut saran pengerjaan)

Ikuti fase 0–6 di `docs/07-IMPLEMENTATION-PHASES.md`; daftar berikut merinci backlog fitur yang harus ditutup per fase.

- [ ] **Skema auth:** migration/rollback draft tersedia di `db/02_auth_schema.sql` dan `db/02_auth_schema_rollback.sql`; perlu review pemilik DB dan eksekusi manual setelah backup. Perubahan meliputi tabel `ROLE`, field akun, dan nullable `EMPLOYEE.BRANCH_ID`.
- [ ] **Gate schema dan acceptance:** F1/F7/F8/F9 sudah memiliki implementasi source, tetapi belum divalidasi terhadap database setelah migrasi dan belum punya test acceptance. Statusnya belum dianggap selesai sampai gate ini terpenuhi.
- [ ] **Seed akun** (BR-08): `ROLE`, `EMPLOYEE` (ADMIN, OFFICER & SUPERVISOR per cabang), akun `MERCHANT`, plus seed data merchant & transaksi dan row `JOB_LOCK`.
- [ ] **Backfill `MERCHANT.LAST_SUCCESS_TRANSACTION_AT`:** script satu kali `db/03_backfill_merchant_last_success.sql` tersedia; eksekusi manual oleh pemilik DB setelah review/backup (tidak dijalankan oleh Dormancy Job).
- [x] **F1 Auth source:** `UserPrincipal`, `MerchantPrincipal`, `SecurityConfig` stateless + JWT, `BCryptPasswordEncoder`, `/api/auth/login`, `/api/auth/merchant/login`, `/api/auth/me`, log login (sukses / gagal). Menunggu schema auth dan acceptance validation.
- [x] **Refresh JWT source:** `/api/auth/refresh`, access/refresh purpose terpisah, refresh token stateless, akun/otorisasi dibaca ulang dari DB. Acceptance validation pending; token tidak dapat dicabut sebelum expiry.
- [x] **Error response source:** Global MVC exception handler dan Spring Security entry point / denied handler memberi format seragam `{ status, message, errors?, path }`. Acceptance validation pending.
- [x] **Otorisasi source** pada F2–F6:
  - `@PreAuthorize` per endpoint sesuai matriks yang sudah didefinisikan
  - `branchId` OFFICER / SUPERVISOR dari token; ADMIN dapat memilih cabang
  - Cek cabang merchant → `403`
  - PUT reactivation cek ownership; SUPERVISOR / MERCHANT ditolak
  - `employee_id` POST reaktivasi dari token
- [ ] **Acceptance otorisasi:** uji matriks role, lintas cabang, lintas employee, dan ownership belum tersedia.
- [x] **F9 Simulasi source:** `GET /api/simulations/merchants/{id}/qris-code`, `POST /api/simulations/transactions`; status dan branch access menunggu acceptance validation.
- [x] **F7 Registrasi source:** `POST /api/merchants/register` (publik); status DB menunggu schema auth dan acceptance validation.
- [x] **F8 Portal merchant source:** `/api/merchant-portal/*`; isolasi merchant menunggu acceptance validation.
- [ ] **Master data ADMIN** (kelola EMPLOYEE / ROLE / MERCHANT): endpoint belum didefinisikan, lihat open issue #9.
- [ ] **Non-functional acceptance** B3.8 / B3.9: health endpoint actuator dan Prometheus dikonfigurasi; Logback JSON dan test suite belum tersedia.
- [ ] Enum opsional: `Role.roleName`, `QrisTransaction.transactionStatus` → `TransactionStatus`.

## Open issues / ambiguitas di dokumen sumber

| #   | Isu                                                                                                                                                                                                              | Default sementara                                                                                                                                                          |
| --- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| 1   | DDL tidak ikut di dokumen; B2 hanya ringkasan                                                                                                                                                                    | Baca file DDL sebelum menyentuh entity                                                                                                                                     |
| 2   | B2 bilang "8 Tabel + tambahan", tapi menyebut 9 tabel existing + `ROLE`. Kolom `address` / `phone` merchant (dipakai di registrasi) tidak ada di daftar kolom tambahan                                           | Cek DDL, pastikan semua entity ada dan kolom `address` / `phone` tersedia                                                                                                  |
| 3   | `cycle_number` dipakai di watchlist dan guideline tipe, tapi tidak ada di daftar kolom BR-03 / BR-05, dan kapan naiknya tidak dijelaskan                                                                         | Cek DDL; jangan ubah semantik siklus tanpa konfirmasi                                                                                                                      |
| 4   | Dua sumber `inactive_days`: list merchant dari `last_success_transaction_at` (F2), watchlist dari `COALESCE(dh.inactive_days, ...)` (F4). Bisa beda kalau job belum jalan                                        | Pakai sesuai spec masing-masing, tandai kalau ketemu mismatch                                                                                                              |
| 5   | ~~Query SQL pakai `TRUNC(SYSDATE)` (timezone server DB), sedangkan BR-02 minta Asia/Jakarta~~ **Resolved**: semua waktu aplikasi diambil dari DB (`DbClock` → `CAST(SYSTIMESTAMP AS TIMESTAMP)`) dan timezone OS/container server DB dikunci `Asia/Jakarta` | Pastikan `TZ=Asia/Jakarta` di OS/container Oracle DB dan verifikasi `SELECT SYSTIMESTAMP FROM DUAL` berakhiran `+07:00` |
| 6   | "IT Operations" disebut sebagai pengguna di A1 tapi tidak ada role-nya (hanya ADMIN / OFFICER / SUPERVISOR / MERCHANT)                                                                                           | Anggap pakai role `ADMIN`                                                                                                                                                  |
| 7   | Watchlist: `INACTIVE` masuk atau tidak ("jika disepakati")                                                                                                                                                       | Default: `DORMANT` saja                                                                                                                                                    |
| 8   | Dokumen update terpotong setelah B3.6 (logic F5, baris ke-400). F6, B3.8, B3.9, B4, dan guideline tipe data tidak ikut, jadi bagian itu masih dari versi sebelumnya dan perubahan terbarunya mungkin belum masuk | Tempel sisa dokumen supaya bisa di-merge. Update refactoring: `last_success_transaction_at` kini di-update saat transaksi `SUCCESS` dicatat; job hanya membaca nilai tersimpan (BR-03/BR-10, docs/05). |
| 9   | BR-06: ADMIN "kelola master data & akun (EMPLOYEE / ROLE / MERCHANT)", tapi tidak ada fitur / endpoint untuk itu                                                                                                 | Jangan dibangun dulu; konfirmasi scope (kemungkinan F10+)                                                                                                                  |
| 10  | Dua set endpoint simulasi: `/api/simulations/*` (BR-10) dan `/api/merchant-portal/*` (BR-12)                                                                                                                     | Portal endpoint memanggil service yang sama dengan `/api/simulations/*`; ownership dicek di service                                                                        |
| 11  | Matriks BR-06: OFFICER boleh simulasi tanpa keterangan "cabang sendiri"                                                                                                                                          | Terapkan cek cabang untuk OFFICER (`403` jika beda), sesuai prinsip branch-level                                                                                           |
| 12  | Tabel `ROLE` hanya `ADMIN` / `OFFICER` / `SUPERVISOR`; `MERCHANT` bukan baris `ROLE`, tapi `hasRole('MERCHANT')` dipakai                                                                                         | Authority `ROLE_MERCHANT` di-set saat login merchant, tanpa baris di `ROLE`                                                                                                |
| 13  | Matriks BR-06: MERCHANT "Detail merchant: Milik sendiri", tapi B3.3: "MERCHANT tidak akses (detail via portal)"                                                                                                  | `GET /api/merchants/{id}` → `403` untuk MERCHANT; detail via `/api/merchant-portal/profile`                                                                                |
| 14  | JWT: masa berlaku, claim, refresh tidak dispesifikasikan                                                                                                                                                         | Diselesaikan: access dan refresh JWT memiliki purpose serta expiry terpisah; refresh stateless dan tidak dapat dicabut sebelum expiry                                      |
| 15  | Kode error login gagal dan registrasi (duplikat, branch / category invalid) tidak didefinisikan                                                                                                                  | Login gagal / token invalid → `401`; duplikat `username` → `409`; `branchId` / `categoryId` tidak ada → `404` (sejalan dengan `merchantId` di reaktivasi) |
| 16  | `/api/auth/me` ada di versi dokumen sebelumnya, tidak di update terbaru                                                                                                                                          | Tetap dibuat, murah dan berguna untuk frontend                                                                                                                             |
| 17  | Nama field payload simulasi transaksi tidak dispesifikasikan                                                                                                                                                     | Ikuti kolom `QRIS_TRANSACTION` di DDL                                                                                                                                      |
| 18  | Bagian B4 (frontend per halaman) dan A2, A3, A5, A6 tidak ikut di dokumen sumber                                                                                                                                 | Lampirkan sebelum agent mengerjakan frontend                                                                                                                               |

### Resolved oleh update BRD

| Isu lama                                     | Keputusan                                                                                                             |
| -------------------------------------------- | --------------------------------------------------------------------------------------------------------------------- |
| SUPERVISOR boleh assign follow-up atau tidak | Tidak. SUPERVISOR read-only; assign hanya ADMIN, OFFICER hanya untuk dirinya                                          |
| Akses `/api/jobs` untuk non-ADMIN            | ADMIN saja (manual run, list, detail)                                                                                 |
| Request body login                           | `username` + `password` (BCrypt), bukan `employee_code`                                                               |
| Password hashing                             | Diimplementasi (BCrypt) untuk EMPLOYEE dan MERCHANT; mock token diganti JWT                                           |
| Refresh token                                | JWT stateless dengan purpose terpisah; refresh membaca ulang akun aktif dan otorisasi dari DB, tanpa token revocation |
| Error response                               | Format seragam `{ status, message, errors?, path }` untuk MVC dan Spring Security; validasi menambahkan `errors` per field |

## Catatan frontend (yang diketahui)

Stack: React + TypeScript + Vite + Ant Design. Halaman dari BRD asli: Login, Dashboard, Merchant List, Merchant Detail, Watchlist, Follow-up / Reaktivasi, Job Log. Struktur `src/`, Auth & Routing mengikuti BRD asli.

Adjustment yang berlaku:

- Tag warna `ReactivationStatus` untuk follow-up, `MerchantStatus` untuk status merchant.
- `inactiveReason` ditampilkan dengan label spasi uppercase (`inactiveReasonLabel`).

Dampak update (halaman belum didefinisikan di dokumen sumber, perlu konfirmasi): login employee vs login merchant, halaman registrasi merchant (publik), portal merchant (profil, riwayat transaksi, QRIS simulasi, simulasi transaksi), dan menu / route yang disembunyikan per role.

## Definition of Done per fitur

- Sesuai rule di `02-BUSINESS-RULES.md` dan tipe di `03-DATA-MODEL-AND-TYPES.md`.
- Error code sesuai konvensi `04-API-SPEC.md`; akses sesuai matriks role.
- `passwordHash` tidak muncul di response, log, atau `toString()`.
- Test untuk rule yang disentuh (ID BR-xx di nama test).
- Dokumen terkait di-update kalau behavior berubah.
- Status di file ini di-update.

## Prompt siap pakai untuk agent

**Skema auth + seed akun**

```
Baca CLAUDE.md, docs/03-DATA-MODEL-AND-TYPES.md (bagian kolom tambahan untuk auth), docs/02-BUSINESS-RULES.md (BR-06, BR-08) dan file DDL.
Pastikan tabel ROLE dan kolom auth di EMPLOYEE / MERCHANT ada di DDL dan entity (BRANCH_ID employee nullable). Tambahkan seed: ROLE, EMPLOYEE (ADMIN, OFFICER dan SUPERVISOR per cabang), akun MERCHANT.
Hash BCrypt dibuat sekali untuk password demo dan dipakai ulang di seed, jangan hash 1.250x saat seed.
```

**F1 Auth**

```
Baca CLAUDE.md, docs/02-BUSINESS-RULES.md (BR-06), docs/04-API-SPEC.md (F1) dan docs/05-ARCHITECTURE-AND-CONFIG.md (Security).
Implementasikan F1: UserPrincipal, MerchantPrincipal, SecurityConfig stateless dengan JWT, BCryptPasswordEncoder, POST /api/auth/login (employee), POST /api/auth/merchant/login, GET /api/auth/me, dan structured log untuk setiap percobaan login (sukses / gagal) tanpa password.
Secret JWT dari env APP_TOKEN_SECRET. Hapus sisa mock token employee_code. Tambahkan test. Update docs/06 setelah selesai.
```

**Otorisasi**

```
Baca CLAUDE.md, docs/02-BUSINESS-RULES.md (BR-05, BR-06) dan docs/04-API-SPEC.md (matriks akses).
Terapkan @PreAuthorize di semua controller sesuai matriks. Cek cabang dan kepemilikan di service layer: branchId OFFICER/SUPERVISOR dari token (abaikan request), ADMIN null = semua cabang, PUT reactivation cek kepemilikan (kecuali ADMIN), SUPERVISOR/MERCHANT 403 untuk create/update follow-up, employee_id POST dari token.
Error 403 lewat ResponseStatusException. Tambahkan test RBAC, branch, dan ownership. Open issue #6, #9, #11, #12, #13: pakai default di docs/06 dan laporkan kalau berdampak.
```

**F7 + F8 + F9 (registrasi, portal, simulasi)**

```
Baca CLAUDE.md, docs/02-BUSINESS-RULES.md (BR-10, BR-11, BR-12) dan docs/04-API-SPEC.md (F7, F8, F9).
Implementasikan: POST /api/merchants/register (publik, nilai awal NEVER_ACTIVE, password BCrypt min 8 karakter, merchantCode auto-generate dari sequence format MRC-000001 & username unik), /api/merchant-portal/* (merchantId dari token), dan /api/simulations/* (string QRIS-SIM-{merchantCode}-{random}, insert QRIS_TRANSACTION SUCCESS/FAILED).
Portal dan simulasi memakai service yang sama. Simulasi TIDAK mengubah merchant_status atau last_success_transaction_at; itu tugas job (BR-03). Jangan bangun QR generator atau payment gateway.
Tambahkan test termasuk alur simulasi SUCCESS -> job -> status berubah. Update docs/06 setelah selesai.
```

**Seed data merchant**

```
Baca docs/02-BUSINESS-RULES.md (BR-08) dan file DDL.
Buat seed script: ±1.250 merchant dengan sebaran ACTIVE ~850, AT_RISK ~170, INACTIVE ~80, DORMANT ~120, NEVER_ACTIVE ~30; transaksi SUCCESS/FAILED konsisten dengan status; last_success_transaction_at dan created_at terisi; seed row JOB_LOCK 'DAILY_DORMANCY_CHECK'.
Verifikasi dengan query agregasi CP1 di docs/05 bahwa sebaran sesuai.
```

**Test suite**

```
Baca docs/05-ARCHITECTURE-AND-CONFIG.md (bagian Testing) dan docs/02-BUSINESS-RULES.md.
Tulis test sesuai tabel Testing, beri ID BR-xx di nama test. Jangan ubah logic produksi; kalau ketemu bug, laporkan dulu.
```
