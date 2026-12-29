# Implementation Phases — Fitur Pending

Dokumen ini memecah pekerjaan tersisa menjadi fase yang bisa dikerjakan dan direview satu per satu. Ikuti business rule dan acceptance criteria pada dokumen 01–06; dokumen ini hanya mengatur urutan dan batas tiap fase.

## Kondisi awal

- Baseline DDL di repo saat ini adalah `db/DDL_EXISTING.sql`; `db/01_create_tables.sql` tidak ada. Draft migrasi auth ada di `db/02_auth_schema.sql` dan belum dieksekusi.
- DDL baseline belum memuat tabel `ROLE`, `EMPLOYEE.USERNAME`, `EMPLOYEE.PASSWORD_HASH`, `EMPLOYEE.ROLE_ID`, atau kolom auth merchant. Entity source sudah memodelkan sebagian kolom tersebut.
- Belum ada source test di `src/test/`. Test acceptance yang disebut di fase-fase berikut belum tersedia.
- Jangan menjalankan migrasi ke database. Script skema disiapkan untuk review; pemilik DB yang melakukan backup, review dan eksekusi.

## Fase 0 — Baseline dan migrasi skema auth

**Progress:** baseline DDL sudah ditemukan dan migration/rollback draft tersedia di `db/02_auth_schema.sql` serta `db/02_auth_schema_rollback.sql`. Keduanya belum dieksekusi. `ADDRESS`/`PHONE` merchant sudah ada di baseline; migration hanya menambahkannya bila tidak ditemukan.

**Tujuan:** buat entity dapat dipakai terhadap skema database yang direncanakan tanpa mengubah baseline existing.

- Pastikan `DDL_EXISTING.sql` memang baseline resmi dan pertahankan sebagai snapshot. Catat konflik tipe/constraint pada fase ini.
- Review migration dan rollback yang sudah disiapkan: tambah tabel ROLE; kolom auth EMPLOYEE/MERCHANT; ubah `EMPLOYEE.BRANCH_ID` agar nullable untuk ADMIN; cek ADDRESS/PHONE idempoten.
- Tambahkan akun fields sebagai nullable terlebih dulu. Definisikan urutan backfill/seed, lalu constraint `NOT NULL`, `UNIQUE`, dan FK sesudah data siap.
- Cocokkan `EMPLOYEE.IS_ACTIVE` DDL `CHAR` Y/N dengan Boolean converter entity; Merchant `IS_ACTIVE` perlu tipe dan constraint yang sama-sama eksplisit di migration/entity.
- **Acceptance:** migrasi/rollback reviewable dan tidak dieksekusi; seluruh kolom entity yang dibutuhkan terpetakan ke baseline + migration; script menyebut precondition serta risiko rollback data.
- **Gate:** pemilik DB meninjau dan menjalankan migration di lingkungan yang disiapkan sebelum login diuji terhadap DB.

## Fase 1 — F1 autentikasi employee dan merchant

**Progress source:** login employee/merchant, `/api/auth/me`, `/api/auth/refresh`, BCrypt, JWT HS256 access/refresh purpose, filter stateless, dan structured login log sudah ditambahkan. Refresh rereads akun aktif dan authorization context dari DB. Belum dapat divalidasi ke DB sebelum gate fase 0; acceptance test juga belum tersedia.

**Tujuan:** login username/password, BCrypt dan JWT sesuai BR-06.

- Implementasikan principal employee `{employeeId, username, role, branchId}` dan merchant `{merchantId, username, merchantCode}`; authority memakai `ROLE_<NAME>`.
- Implementasikan `POST /api/auth/login`, `POST /api/auth/merchant/login`, `POST /api/auth/refresh`, dan `GET /api/auth/me`; access dan refresh JWT stateless memakai secret `APP_TOKEN_SECRET` dengan expiry terpisah.
- Pakai BCrypt untuk verifikasi password, cek `is_active`, samakan respons kegagalan login, dan structured-log untuk login sukses/gagal tanpa password/hash.
- Tambahkan encoder, parser/filter JWT dan aturan endpoint publik minimum: login, register (saat F7), health. Endpoint lainnya memerlukan autentikasi.
- **Acceptance:** login employee/merchant, refresh expiry/purpose/akun nonaktif, access vs refresh token, dan token context; password tidak muncul di response/log. Refresh tidak bisa dicabut sebelum expiry.
- **Gate:** migration fase 0 sudah diterapkan oleh pemilik DB di environment test.

## Fase 2 — BR-06 otorisasi untuk F2–F6

**Progress source:** method authorization, scope cabang, dan ownership follow-up sudah ditambahkan pada endpoint yang ada. Matriks akses belum acceptance-tested.

**Tujuan:** tutup akses data dan operasi internal sebelum fitur merchant publik dibuka.

- Tambahkan `@PreAuthorize` pada semua controller sesuai matriks `docs/04-API-SPEC.md`.
- Resolve `branchId`, `employeeId`, dan `merchantId` dari principal di service; request tidak boleh mengganti identity/scope token. ADMIN `branchId=null` berarti semua cabang.
- Terapkan pemeriksaan cabang dan ownership follow-up, termasuk ADMIN override, OFFICER hanya miliknya, serta SUPERVISOR read-only.
- **Acceptance:** matriks seluruh role, cabang lain, employee lain, merchant lain, branch override, dan endpoint jobs menghasilkan status sesuai 403/akses yang ditentukan.
- **Gate:** semua endpoint F2–F6 terproteksi; tidak ada `permitAll` global.

## Fase 3 — F9 simulasi untuk staff dan alur job

**Progress source:** endpoint QRIS string dan transaksi simulasi untuk staff sudah ditambahkan. Uji alur transaksi-success ke job belum ada.

**Tujuan:** simulasi QRIS internal sesuai BR-10 tanpa memproses pembayaran.

- Tambahkan endpoint QRIS simulation string dan insert transaksi; izinkan ADMIN/OFFICER sesuai matriks, SUPERVISOR ditolak.
- Validasi transaksi hanya `SUCCESS`/`FAILED` untuk endpoint simulasi. Insert saja; jangan mengubah status merchant atau last-success cache dari endpoint simulasi.
- Uji alur `SUCCESS` → dormancy job memperbarui status/cache/history, dan `FAILED` tidak mempengaruhi status.
- **Acceptance:** respons QR berformat `QRIS-SIM-{merchantCode}-{random}`; transaksi tertulis ke `QRIS_TRANSACTION`; status merchant hanya berubah lewat job.

## Fase 4 — F7 registrasi merchant publik

**Progress source:** endpoint register dan validasi awal, kode unik, referensi branch/category, BCrypt, serta nilai awal merchant sudah ditambahkan. DB acceptance menunggu migration auth.

**Tujuan:** buat merchant baru beserta akun portal dengan aman.

- Implementasikan `POST /api/merchants/register`, validasi kolom wajib, password minimal 8 karakter, referensi branch/category, kode merchant/username unik.
- Hash password dengan BCrypt; nilai awal `NEVER_ACTIVE`, cycle 0, cache last-success/assigned employee null, registered date Asia/Jakarta, active true.
- Jangan expose password hash. Registrasi publik tidak boleh menerima role/identity internal.
- **Acceptance:** duplicate → 409; payload invalid → 400; branch/category tidak ada → 404; hasil tersimpan dengan nilai awal BR-11.

## Fase 5 — F8 portal merchant

**Progress source:** profil, riwayat transaksi, QRIS, dan simulasi merchant dari principal sudah ditambahkan. Isolasi merchant belum acceptance-tested.

**Tujuan:** merchant hanya melihat dan memakai data miliknya.

- Implementasikan `/api/merchant-portal/profile`, `/transactions`, `/qris-code`, dan `/simulate-transaction` memakai `merchantId` dari token.
- Reuse service F9; tolak akses merchant lain dan log akses portal secara terstruktur tanpa credential.
- **Acceptance:** merchant hanya dapat membaca profil/transaksi sendiri; simulasi melalui portal memasukkan transaksi untuk akun sendiri; endpoint internal tetap tertutup.

## Fase 6 — Kesiapan operasional dan penutupan

**Tujuan:** memenuhi kebutuhan config, pengamatan, test dan roadmap.

- Gunakan environment variables datasource dan `APP_TOKEN_SECRET`; pastikan timezone Jakarta, actuator health/probes dan Prometheus sesuai exposure yang disetujui.
- Lengkapi test BR-01..12 yang belum tersedia, termasuk job idempotensi/concurrency, validasi HTTP, RBAC/ownership, registrasi, isolasi portal dan KPI.
- Pastikan semua error MVC dan Spring Security memakai format seragam `{ status, message, errors?, path }`; test validation, malformed JSON, 401, 403, 404, 409, dan generic 500 tanpa detail internal.
- Update status F1/F7/F8/F9 dan open issues di `docs/06-ROADMAP-AND-OPEN-ISSUES.md` setelah acceptance tiap fase terpenuhi.
- **Acceptance:** suite yang disepakati lulus; tidak ada test source yang bergantung pada DB eksternal tanpa konfigurasi test; metrik/log tidak mengandung password atau secret.

## Konvensi Lombok, DTO, dan auditing

- Entity JPA memakai `@Getter`/`@Setter`, no-args constructor default dari JPA, dan annotation persistence/auditing yang eksplisit. Jangan menambahkan `@Data` atau `@Builder` ke entity tanpa kebutuhan khusus karena equality/toString dapat menyentuh relasi lazy atau credential.
- DTO response immutable berbasis `record` memakai canonical constructor. DTO mutable yang dipetakan lewat `.builder()` harus memiliki `@Builder` dan constructor annotation yang memang diperlukan oleh serializer/framework.
- Service hanya memakai `.builder()` bila DTO tersebut mendeklarasikan `@Builder`; mapping entity → response tetap eksplisit dan tidak pernah mengekspos `passwordHash`.
- `@CreatedDate`/`@LastModifiedDate` hanya pada field audit yang sesuai. Waktu bisnis (`startedAt`, `finishedAt`, `evaluatedAt`, `transactionAt`, `completedAt`) diset oleh service/job. `DORMANCY_HISTORY` append-only: `updatedAt` tidak diisi auditor.
- Enum persistence selalu `@Enumerated(EnumType.STRING)`. `QrisTransaction.transactionStatus` tetap `String` selama enum transaksi dan status DDL belum disepakati.
