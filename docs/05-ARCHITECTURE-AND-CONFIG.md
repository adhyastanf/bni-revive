# 05 — Arsitektur, Job Harian, Security, Config, Testing

## Komponen job (F3)

- `DailyDormancyScheduler`: `@Scheduled(cron = "${app.job.schedule.cron:0 0 0 * * *}", zone = "${app.job.schedule.timezone:Asia/Jakarta}")`
- `DormancyCheckerService.processDormantMerchant(triggeredBy)`: dipanggil scheduler dan endpoint manual `POST /api/jobs/dormancy-check` (ADMIN)
- `StatusCalculator.calculate`: pure function, `ZoneId.of("Asia/Jakarta")`
- `jobTx` (`start` / `finish`): transaksi terpisah untuk lock + `JOB_LOG`

## Alur `processDormantMerchant`

1. Cek cepat ada `JOB_LOG` `RUNNING` → `409`.
2. `jobTx.start(triggeredBy)`: lock `JOB_LOCK` (`PESSIMISTIC_WRITE`, NOWAIT) + insert `JOB_LOG` `RUNNING`. `LockTimeoutException` → `409`.
3. Ambil semua merchant + `last_success_transaction_at` tersimpan (`findAllWithLastSuccess`, baca kolom `MERCHANT`, tanpa agregasi transaksi).
4. Untuk tiap merchant: `StatusCalculator.calculate`.
   - Jika `newStatus != merchant.merchantStatus`: `findByIdForUpdate` (lock merchant, timeout 3 s) → update `merchant_status` dan `updated_at` → insert `DORMANCY_HISTORY` → `processed++`. Job tidak mengubah `last_success_transaction_at`.
   - Jika sama: skip (idempoten).
5. `jobTx.finish(jobLog, SUCCESS, processed, errors, null)`.
6. Exception: catch → `jobTx.finish(FAILED, processed, errors, e.getMessage())` + log error. **Jangan crash scheduler.**
7. Logging structured: `job_log_id`, jumlah processed, duration.

Edge case:

- `NEVER_ACTIVE` yang tiba-tiba punya transaksi `SUCCESS` → `ACTIVE`, catat history (`previous_status = NEVER_ACTIVE`).
- Merchant dengan semua transaksi `FAILED` → tetap `NEVER_ACTIVE`.
- Merchant baru hasil registrasi (BR-11) → `NEVER_ACTIVE` sampai ada transaksi `SUCCESS`.
- Run kedua di hari yang sama → tidak ada history duplikat.

## Alur simulasi → job (BR-10)

```
Merchant DORMANT
  -> POST simulasi transaksi SUCCESS   (insert QRIS_TRANSACTION + update
                                         MERCHANT.last_success_transaction_at
                                         di transaksi yang sama)
  -> job harian / POST /api/jobs/dormancy-check
  -> MERCHANT.merchant_status = ACTIVE (membaca last_success_transaction_at)
  -> DORMANCY_HISTORY (previous_status = DORMANT, current_status = ACTIVE)
```

Simulasi transaksi `FAILED` tidak mengubah status maupun `last_success_transaction_at` (BR-01). Backfill data lama dijalankan sekali lewat `db/03_backfill_merchant_last_success.sql`, bukan oleh job.

## Query agregasi CP1 (verifikasi BR-01)

```sql
SELECT m.merchant_id, m.merchant_name,
       MAX(t.transaction_at) AS last_success_at,
       CASE
           WHEN MAX(t.transaction_at) IS NULL THEN 'NEVER_ACTIVE'
           WHEN TRUNC(SYSDATE) - TRUNC(MAX(t.transaction_at)) >= 90 THEN 'DORMANT'
           WHEN TRUNC(SYSDATE) - TRUNC(MAX(t.transaction_at)) >= 60 THEN 'INACTIVE'
           WHEN TRUNC(SYSDATE) - TRUNC(MAX(t.transaction_at)) >= 30 THEN 'AT_RISK'
           ELSE 'ACTIVE'
       END AS status
FROM MERCHANT m
LEFT JOIN QRIS_TRANSACTION t
  ON t.merchant_id = m.merchant_id
 AND t.transaction_status = 'SUCCESS'
GROUP BY m.merchant_id, m.merchant_name;
```

Adaptasi dialek sesuai versi Oracle XE di lab (`SELECT * FROM v$version;`). `SYSDATE` mengikuti timezone server DB, jadi pastikan konsisten dengan BR-02.

## Security (F1, source implemented; schema/acceptance validation pending)

### Komponen

- `SecurityConfig`: stateless, JWT filter, `BCryptPasswordEncoder`.
- `UserPrincipal` (employee): `employeeId`, `username`, `role`, `branchId`, `isAdmin()`.
- `MerchantPrincipal`: `merchantId`, `username`, `merchantCode`.
- Dua login endpoint terpisah: `/api/auth/login` (employee) dan `/api/auth/merchant/login` (merchant).
- `POST /api/auth/refresh` menerima refresh-purpose JWT; refresh rereads active account and current authorization context from DB. Refresh token JWT stateless tidak bisa dicabut sebelum expiry.
- Publik: `/api/auth/login`, `/api/auth/merchant/login`, `/api/auth/refresh`, `/api/merchants/register`, `/actuator/health`.

### Aturan

- Role lewat `@PreAuthorize` (`hasRole('ADMIN')`, `hasAnyRole('ADMIN','OFFICER')`, `hasAnyRole('ADMIN','OFFICER','SUPERVISOR')`, `hasRole('MERCHANT')`). Authority berformat `ROLE_<NAME>`.
- Cabang dan kepemilikan dicek di **service layer**, bukan di controller:
  - OFFICER / SUPERVISOR: `branchId` dari token, bukan request.
  - ADMIN: `branchId = null` berarti semua cabang, ditangani eksplisit.
  - MERCHANT: `merchantId` dari token.
  - PUT reactivation: `reactivation.employee.employeeId == currentEmployee.employeeId` kecuali ADMIN.
- Login: cari akun by `username` → cek `is_active` → cocokkan BCrypt. Kegagalan tidak membedakan "user tidak ada" vs "password salah" di response.
- Password: BCrypt saja. Tidak plaintext, tidak di response, tidak di log.
- Setiap percobaan login (sukses / gagal) dan setiap akses merchant portal dicatat di structured log (username, tipe akun, hasil; tanpa password).
- Error controller memakai `ApiErrorResponse` (`status`, `message`, `errors`, `path`) melalui `GlobalExceptionHandler`; authentication / authorization filter errors memakai `AuthenticationEntryPoint` / `AccessDeniedHandler` dengan skema yang sama. Jangan mengirim exception internal ke klien.
- Bukti CP4: RBAC + branch authorization + BCrypt + log login gagal + secret via env var.

## Config (referensi snippet, sesuaikan dengan file yang ada)

```yaml
spring:
  datasource:
    url: ${SPRING_DATASOURCE_URL}
    username: ${SPRING_DATASOURCE_USERNAME}
    password: ${SPRING_DATASOURCE_PASSWORD}
  jackson:
    time-zone: Asia/Jakarta
    serialization:
      write-dates-as-timestamps: false
  jpa:
    open-in-view: false
    properties:
      hibernate:
        jdbc:
          time_zone: Asia/Jakarta
  mvc:
    problemdetails:
      enabled: true # opsional

management:
  endpoints:
    web:
      exposure:
        include: health,info,prometheus
  endpoint:
    health:
      probes:
        enabled: true
  prometheus:
    metrics:
      export:
        enabled: true

app:
  job:
    schedule:
      cron: '0 0 0 * * *'
      timezone: Asia/Jakarta
  # JWT secret dan expiry: APP_TOKEN_SECRET, APP_TOKEN_EXPIRATION_SECONDS,
  # APP_TOKEN_REFRESH_EXPIRATION_SECONDS
```

- Profil: `application-dev.yml` / `application-prod.yml` (datasource, cron, logging level, actuator exposure).
- Env var: `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, `APP_TOKEN_SECRET`, `APP_TOKEN_EXPIRATION_SECONDS`, `APP_TOKEN_REFRESH_EXPIRATION_SECONDS`.
- JVM: `-Duser.timezone=Asia/Jakarta` (atau `TimeZone.setDefault` di `main`).

## Observability

- `/actuator/health` (readiness / liveness CP5), Micrometer Prometheus (CP6).
- Logback JSON encoder memuat `job_log_id`, `user`, `endpoint`.

## Testing (bukti CP, ⏳ pending)

| Test                      | Cakupan                                                                                                                                                                                                         |
| ------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Unit `StatusCalculator`   | Boundary 29 / 30 / 59 / 60 / 89 / 90, null transaksi, transaksi masa depan (clamp 0)                                                                                                                            |
| Integration job idempoten | Run 2x di hari yang sama → history tidak dobel                                                                                                                                                                  |
| Integration locking       | Dua eksekusi bersamaan → satu `409`                                                                                                                                                                             |
| Simulasi → job            | Merchant `DORMANT` + transaksi simulasi `SUCCESS` + job → `ACTIVE`, history `DORMANT` → `ACTIVE`. Transaksi `FAILED` → status tetap                                                                             |
| Login employee            | Sukses, password salah, akun `is_active=false`, user tidak ada; semua tercatat di log                                                                                                                           |
| Login merchant            | Sama seperti employee, lewat endpoint merchant                                                                                                                                                                  |
| Refresh JWT               | Access JWT diterima API; refresh JWT ditolak API biasa; refresh berlaku menerbitkan access baru; expiry, purpose salah, akun nonaktif → `401`                                                                   |
| Error responses           | Validation / malformed JSON `400`; missing / invalid auth `401`; forbidden `403`; missing resource `404`; conflict `409`; unexpected exception `500` generik. MVC dan security response memakai format seragam (`status`, `message`, `errors`, `path`) |
| RBAC                      | Setiap role vs matriks di `04-API-SPEC.md`; SUPERVISOR tidak bisa create / update follow-up; MERCHANT tidak bisa akses endpoint employee                                                                        |
| Branch authorization      | OFFICER / SUPERVISOR beda cabang → `403`; override `branchId` di request diabaikan; ADMIN `branchId=null` lihat semua                                                                                           |
| Ownership                 | OFFICER update follow-up milik OFFICER lain → `403`; ADMIN boleh                                                                                                                                                |
| Merchant isolation        | MERCHANT akses data merchant lain (portal / simulasi) → `403`                                                                                                                                                   |
| Password                  | Disimpan BCrypt (bukan plaintext); `passwordHash` tidak ada di response manapun                                                                                                                                 |
| Registrasi                | Duplikat `username`, password < 8, branch / category invalid, `merchantCode` auto-generate `MRC-000001` dari sequence, nilai awal `NEVER_ACTIVE`, cycle 0, `last_success_transaction_at` null                        |
| Validasi payload          | Semua kasus `400` di BR-05 dan simulasi (status selain `SUCCESS` / `FAILED`)                                                                                                                                    |
| Transisi reaktivasi       | Semua transisi valid / invalid, terminal → `409`, duplikasi aktif → `409`                                                                                                                                       |
| KPI                       | Rate 4 desimal `HALF_UP`, denominator 0 → 0                                                                                                                                                                     |
