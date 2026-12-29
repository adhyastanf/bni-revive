# BNI REVIVE — Agent Context

QRIS Merchant Dormancy Monitoring & Reactivation System. Sistem internal **simulasi** (ALP), bukan sistem produksi BNI dan bukan pengganti wondr Merchant. Alur utama: **Deteksi → Monitoring → Reaktivasi**. Ada juga portal merchant simulasi (registrasi, login, barcode & transaksi simulasi).

**Stack:** Java Spring Boot · Spring Security (JWT + BCrypt) · JPA/Hibernate · Oracle XE · Frontend React + TypeScript + Vite + Ant Design.

## Peta dokumen

| File                                 | Isi                                                               | Baca kalau...                              |
| ------------------------------------ | ----------------------------------------------------------------- | ------------------------------------------ |
| `docs/01-BRD.md`                     | Identitas produk, scope, user, fitur F1–F9, metrik bisnis         | butuh konteks "kenapa"                     |
| `docs/02-BUSINESS-RULES.md`          | BR-01 s/d BR-12 (rule wajib, termasuk RBAC, registrasi, simulasi) | ngoding logic apa pun                      |
| `docs/03-DATA-MODEL-AND-TYPES.md`    | Entity, enum, aturan tipe data, tabel auth                        | nyentuh entity / DTO / query               |
| `docs/04-API-SPEC.md`                | Endpoint, validasi, error code, matriks akses per role            | nyentuh controller / service               |
| `docs/05-ARCHITECTURE-AND-CONFIG.md` | Job harian, locking, security (JWT/BCrypt), config, testing       | job / scheduler / security / config / test |
| `docs/06-ROADMAP-AND-OPEN-ISSUES.md` | Status fitur, pending, ambiguitas, prompt task                    | mulai task baru                            |
| `docs/07-IMPLEMENTATION-PHASES.md`   | Fase pengerjaan F1–F9, gate, acceptance, konvensi DTO/entity      | mulai fitur pending / handoff              |

## Aturan non-negotiable

1. **Sumber kebenaran struktur data = baseline DDL (`db/DDL_EXISTING.sql` saat ini) + migrasi berurutan (`db/02_*.sql`, dst.).** Jangan edit baseline untuk perubahan baru. Kalau dokumen konflik dengan DDL/migrasi, laporkan konflik dan jangan putuskan diam-diam.
2. **Semua enum** pakai `@Enumerated(EnumType.STRING)`. Jangan pernah ORDINAL (melanggar BR-01).
3. **Semua waktu** = `LocalDateTime`, zona `Asia/Jakarta`. Tidak ada `Instant`. `LocalDate` hanya untuk `Merchant.registeredAt`.
4. **Tipe angka:** ID / FK / count / agregat = `Long`; `cycleNumber`, `page`, `size`, `months` = `Integer`; uang & rate = `BigDecimal` (rate: 4 desimal `HALF_UP`, 0 jika denominator 0). Dilarang `double` / `float` untuk uang.
5. **Status merchant** dihitung dari transaksi `SUCCESS` terakhir saja. Transaksi `FAILED` tidak dihitung sebagai aktivitas.
6. **Nilai status** persis: `ACTIVE`, `AT_RISK`, `INACTIVE`, `DORMANT`, `NEVER_ACTIVE` (underscore, bukan spasi).
7. **Error code** konsisten: `400` validasi, `401` autentikasi, `403` otorisasi (role / cabang / kepemilikan), `404` not found, `409` konflik / transisi ilegal / duplikasi. API mengembalikan format seragam `{ status, message, errors?, path }`; validasi menyertakan `errors` per field. Gunakan `ResponseStatusException` untuk error bisnis dan jangan bocorkan exception/database detail.
8. **Job harian harus idempoten** dan tidak boleh bikin scheduler crash.
9. **`DORMANCY_HISTORY` append-only.** Jangan pernah update / delete barisnya.
10. **Password = BCrypt** (`BCryptPasswordEncoder`) untuk EMPLOYEE dan MERCHANT. Tidak pernah plaintext, tidak pernah dikembalikan di response (DTO tanpa `passwordHash`), tidak pernah masuk log. Mock token berbasis `employee_code` **sudah tidak dipakai**; auth = JWT.
11. **Prinsip akses:** _role menentukan apa yang boleh, branch menentukan data mana yang boleh diakses._ Role dicek lewat `@PreAuthorize`; cabang dan kepemilikan dicek di **service layer** (→ `403`).
12. **`branchId`, `employeeId`, `merchantId` untuk otorisasi selalu dari token**, bukan dari request. ADMIN `branchId = null` berarti semua cabang (eksplisit, bukan "lupa filter").
13. **MERCHANT hanya akses data miliknya.** Tidak boleh akses merchant lain, watchlist, dashboard, job log, atau follow-up.
14. **Simulasi barcode / transaksi bukan payment gateway.** Hanya string `QRIS-SIM-...` dan insert `QRIS_TRANSACTION`. Status merchant **tidak** diubah langsung oleh simulasi, hanya oleh job dormancy (BR-03).
15. **Tidak ada tabel `PERMISSIONS`.** Role lewat `EMPLOYEE.ROLE_ID` + Spring Security.
16. **Dependency injection:** bean Spring memakai constructor injection; semua dependency constructor dideklarasikan sebagai field `final` dan constructor digenerate dengan Lombok `@RequiredArgsConstructor`. Jangan gunakan field injection (`@Autowired`). Constructor non-DI seperti JPA no-args, exception, atau utility private constructor mengikuti kebutuhan frameworknya.
17. **Kredensial & secret** lewat env var (DB, `APP_TOKEN_SECRET`), jangan hardcode.
18. **Threshold hari (30/60/90)** = usulan business rule simulasi, bukan kebijakan resmi BNI. Jangan ditulis seolah resmi.
19. List endpoint pakai **DTO projection** + pagination, bukan entity langsung.

## Konvensi kode

- Satu service method utuh lebih disukai daripada dipecah jadi banyak helper kecil saat refactor (contoh: `processDormantMerchant`). Jangan decompose kecuali diminta.
- Entity: hapus `@OneToMany @JoinColumn` unidirectional. Relasi ke arah child dilakukan lewat repository query.
- `JobLock.jobName` = PK `String`, jadi `JpaRepository<JobLock, String>`.
- Label display enum dengan spasi (mis. `QRIS BANK LAIN`) lewat `getLabel()`, bukan lewat nilai DB.
- Authority Spring: `ROLE_<NAME>` (`ROLE_ADMIN`, `ROLE_OFFICER`, `ROLE_SUPERVISOR`, `ROLE_MERCHANT`) supaya `hasRole('ADMIN')` dst. bekerja.
- Entity JPA memakai getter/setter dan listener auditing; hindari `@Data`/`@Builder` pada entity kecuali ada alasan eksplisit.
- DTO record memakai constructor; DTO yang dipanggil dengan `.builder()` wajib memiliki `@Builder`. Mapping response eksplisit, tanpa credential.
- `@CreatedDate`/`@LastModifiedDate` hanya untuk timestamp audit. Waktu domain/job diisi oleh service; `DORMANCY_HISTORY` tetap append-only dan `updatedAt` tidak diaudit.

## Cara kerja agent

1. Baca dokumen yang relevan **sebelum** ngoding. Untuk entity / query, baca juga file DDL.
2. Kalau dokumen ambigu atau konflik, cek `docs/06-ROADMAP-AND-OPEN-ISSUES.md` dulu. Kalau belum tercatat, tanya user atau tambahkan ke sana. Jangan menebak lalu lanjut.
3. Jangan ubah business rule diam-diam. Kalau behavior berubah, update dokumen terkait di commit yang sama.
4. Setelah selesai fitur, update status di `docs/06-ROADMAP-AND-OPEN-ISSUES.md`.
5. Tambahkan test untuk logic baru (lihat bagian testing di `docs/05-ARCHITECTURE-AND-CONFIG.md`).

## Commands (isi sesuai repo)

```
# build backend   : <isi>
# run backend     : <isi>
# test backend    : <isi>
# run frontend    : <isi>
# lint / typecheck: <isi>
```
