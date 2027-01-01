# 03 — Data Model & Guideline Tipe Data

> **Sumber kebenaran struktur data = DDL (`01_create_tables`).** Dokumen ini ringkasan. Kalau beda dengan DDL, DDL menang dan perbedaan dicatat di `06-ROADMAP-AND-OPEN-ISSUES.md`.
> Agent: baca file DDL sebelum menyentuh entity atau query.

## Tabel yang disebut di dokumen

Existing: `BRANCH`, `MERCHANT_CATEGORY`, `MERCHANT`, `EMPLOYEE`, `QRIS_TRANSACTION`, `REACTIVATION`, `DORMANCY_HISTORY`, `JOB_LOG`, `JOB_LOCK`.

Tambahan (BR-06 / BR-11): `ROLE`, serta kolom baru di `EMPLOYEE` dan `MERCHANT`.

### Kolom tambahan untuk auth

| Tabel      | Kolom                                                                      | Catatan                                                                 |
| ---------- | -------------------------------------------------------------------------- | ----------------------------------------------------------------------- |
| `ROLE`     | `ROLE_ID` (PK), `ROLE_NAME`                                                | `ADMIN` / `OFFICER` / `SUPERVISOR`                                      |
| `EMPLOYEE` | `USERNAME` (unique), `PASSWORD_HASH` (BCrypt), `ROLE_ID` (FK), `IS_ACTIVE` | `BRANCH_ID` **nullable** (ADMIN = semua cabang). `EMPLOYEE_CODE` unique + `CK_EMPLOYEE_CODE_FORMAT`: `^(ADM\|OFF\|SUP\|EMP)-[0-9]{3}$` |
| `MERCHANT` | `USERNAME` (unique), `PASSWORD_HASH` (BCrypt), `IS_ACTIVE`                 | Untuk login portal merchant. `MERCHANT_CODE` unique, di-generate dari `SEQ_MERCHANT_CODE` dengan format `MRC-000001` |

`MERCHANT` sebagai role/authority **tidak** ada di tabel `ROLE`; lihat open issue di `06-ROADMAP-AND-OPEN-ISSUES.md`.

## Enum (semua `@Enumerated(EnumType.STRING)` + check constraint DB `IN (...)`)

| Enum                 | Nilai                                                                                                                     |
| -------------------- | ------------------------------------------------------------------------------------------------------------------------- |
| `MerchantStatus`     | `ACTIVE`, `AT_RISK`, `INACTIVE`, `DORMANT`, `NEVER_ACTIVE`                                                                |
| `ReactivationStatus` | `PENDING`, `CONTACTED`, `SCHEDULED`, `COMPLETED`, `FAILED`, `CANCELLED`                                                   |
| `InactiveReason`     | `TUNAI`, `QRIS_BANK_LAIN`, `KENDALA_TEKNIS`, `KENDALA_SETTLEMENT`, `BELUM_PAHAM`, `USAHA_TUTUP`, `BELUM_PERNAH_TRANSAKSI` |
| `JobExecutionStatus` | `RUNNING`, `SUCCESS`, `FAILED`                                                                                            |
| `TriggeredBy`        | `SCHEDULER`, `MANUAL`                                                                                                     |

- Nilai DB = nama enum uppercase underscore.
- Label display dengan spasi (`QRIS BANK LAIN`) lewat `getLabel()` / field `inactiveReasonLabel` di DTO, bukan di DB.
- Opsional nanti: `TransactionStatus` (`SUCCESS`/`FAILED`) dan enum untuk `Role.roleName`. Sementara masih `String`.

## Guideline tipe Java

| Tipe            | Dipakai untuk                                                                         | Contoh                                                                                                                                                                        |
| --------------- | ------------------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `Long`          | ID, FK, count / agregat, `inactiveDays`, `durationMs`, `processedCount`, `errorCount` | `merchantId`, `branchId`, `roleId`, `jobLogId`, `total`, `count`                                                                                                              |
| `Integer`       | Nilai kecil pasti                                                                     | `cycleNumber`, `currentCycleNumber`, `page`, `size`, `months`                                                                                                                 |
| `BigDecimal`    | Uang, rate / KPI                                                                      | `transactionAmount` (`precision=15, scale=2`), `dormancyRate`, `reactivationSuccessRate`                                                                                      |
| `LocalDateTime` | **Semua** field waktu (zona Asia/Jakarta)                                             | `createdAt`, `updatedAt`, `startedAt`, `finishedAt`, `evaluatedAt`, `lastTransactionAt`, `transactionAt`, `followUpAt`, `completedAt`, `lastSuccessTransactionAt`, `lockedAt` |
| `LocalDate`     | Tanggal tanpa waktu                                                                   | `Merchant.registeredAt`                                                                                                                                                       |
| `String`        | Teks, kode, kredensial                                                                | `merchantCode`, `merchantName`, `address`, `phone`, `notes`, `actionTaken`, `username`, `passwordHash`, `roleName`, `transactionStatus`                                       |
| `Boolean`       | Flag                                                                                  | `Employee.isActive`, `Merchant.isActive`                                                                                                                                      |

## Aturan spesifik

1. ID & FK → `Long` (`merchantId`, `branchId`, `categoryId`, `employeeId`, `roleId`, `jobLogId`, `transactionId`, `reactivationId`, `dormancyHistoryId`). PK entity boleh dinamai `id` (kolom `XXX_ID`).
2. Count / agregat → `Long`. Jangan `Integer` untuk `COUNT(*)` (Oracle `NUMBER` → `Long`).
3. Uang → `BigDecimal`. Rate → `BigDecimal` 4 desimal `RoundingMode.HALF_UP`, 0 jika denominator 0.
4. Waktu → `LocalDateTime`. Tidak ada `Instant`.
5. `Merchant.merchantStatus` → `@Enumerated(STRING)`, wajib.
6. `inactiveReason` → nullable (opsional saat `PENDING`).
7. `cycleNumber` → `Integer`, `nullable=false`, default 0 (di `Merchant.currentCycleNumber`, `DormancyHistory.cycleNumber`, `Reactivation.cycleNumber`).
8. `JobLock.jobName` → PK `String` (`VARCHAR2(100)`), `JpaRepository<JobLock, String>`.
9. `DormancyHistory` append-only → `updatedAt` nullable dan tidak pernah di-update; `previousStatus` nullable.
10. JSON → `write-dates-as-timestamps: false` (ISO string).
11. Hapus `@OneToMany @JoinColumn` unidirectional: `Employee.merchants`, `Merchant.dormancyHistories`, `JobLog.dormancyHistories`, `MerchantCategory.merchants`.
12. `countDormantByBranch` → native query (JOIN `BRANCH`).
13. **`passwordHash`** → `String`, kolom cukup panjang untuk hash BCrypt (60 karakter). **Tidak boleh** muncul di DTO response, log, atau `toString()`. Mapping entity → DTO eksplisit (jangan expose entity).
14. **`Employee.branchId`** → `Long` nullable (boxed). `null` = ADMIN, semua cabang.
15. **`username`** → `String`, unik per tabel (`EMPLOYEE.USERNAME`, `MERCHANT.USERNAME`).
16. **`Employee.role`** → relasi via `ROLE_ID` ke entity `Role`. Field `Employee.roleName` (versi sebelumnya) digantikan oleh `Role.roleName`.
17. **Transaksi simulasi** → `transactionStatus` hanya `SUCCESS` / `FAILED`; nilai lain → `400`. `transactionAmount` `BigDecimal` (`precision=15, scale=2`).

## Tabel ringkas per entity

| Entity             | Field                                                                                   | Tipe                                          |
| ------------------ | --------------------------------------------------------------------------------------- | --------------------------------------------- |
| `Merchant`         | `merchantId`, `branchId`, `categoryId`, `assignedEmployeeId`                            | `Long`                                        |
|                    | `merchantCode`, `merchantName`, `username`, `passwordHash`                              | `String`                                      |
|                    | `address`, `phone` (opsional, cek DDL)                                                  | `String`                                      |
|                    | `merchantStatus`                                                                        | `MerchantStatus`                              |
|                    | `currentCycleNumber`                                                                    | `Integer`                                     |
|                    | `isActive`                                                                              | `Boolean`                                     |
|                    | `registeredAt`                                                                          | `LocalDate`                                   |
|                    | `createdAt`, `updatedAt`, `lastSuccessTransactionAt`                                    | `LocalDateTime`                               |
| `DormancyHistory`  | `dormancyHistoryId`, `merchantId`, `jobLogId`, `inactiveDays`                           | `Long`                                        |
|                    | `cycleNumber`                                                                           | `Integer`                                     |
|                    | `evaluatedAt`, `lastTransactionAt`, `createdAt`, `updatedAt`                            | `LocalDateTime`                               |
|                    | `previousStatus`, `currentStatus`                                                       | `MerchantStatus`                              |
| `Reactivation`     | `id`                                                                                    | `Long`                                        |
|                    | `cycleNumber`                                                                           | `Integer`                                     |
|                    | `status`                                                                                | `ReactivationStatus`                          |
|                    | `inactiveReason`                                                                        | `InactiveReason`                              |
|                    | `followUpAt`, `completedAt`, `createdAt`, `updatedAt`                                   | `LocalDateTime`                               |
| `QrisTransaction`  | `id`                                                                                    | `Long`                                        |
|                    | `transactionAmount`                                                                     | `BigDecimal` (15, 2)                          |
|                    | `transactionAt`, `createdAt`                                                            | `LocalDateTime`                               |
|                    | `transactionStatus`                                                                     | `String` (`SUCCESS` / `FAILED`)               |
| `JobLog`           | `id`, `processedCount`, `errorCount`, `durationMs`                                      | `Long`                                        |
|                    | `executionStatus`                                                                       | `JobExecutionStatus`                          |
|                    | `triggeredBy`                                                                           | `TriggeredBy`                                 |
|                    | `startedAt`, `finishedAt`, `createdAt`                                                  | `LocalDateTime`                               |
| `JobLock`          | `jobName`                                                                               | `String` (PK)                                 |
|                    | `lockedAt`                                                                              | `LocalDateTime`                               |
| `Employee`         | `id`, `roleId`                                                                          | `Long`                                        |
|                    | `branchId`                                                                              | `Long` (nullable, ADMIN)                      |
|                    | `employeeCode`, `employeeName`, `username`, `passwordHash`                              | `String`                                      |
|                    | `isActive`                                                                              | `Boolean`                                     |
|                    | `createdAt`, `updatedAt`                                                                | `LocalDateTime`                               |
| `Role`             | `id`                                                                                    | `Long`                                        |
|                    | `roleName`                                                                              | `String` (`ADMIN` / `OFFICER` / `SUPERVISOR`) |
| `MerchantCategory` | `id`                                                                                    | `Long`                                        |
|                    | `createdAt`, `updatedAt`                                                                | `LocalDateTime`                               |
| DTO KPI            | `dormancyRate`, `reactivationSuccessRate`, `followUpCompletionRate`, `cancellationRate` | `BigDecimal`                                  |
|                    | `totalMerchant`, `active`, `atRisk`, `inactive`, `dormant`, `neverActive`               | `Long`                                        |

## Principal (security context, bukan entity)

| Principal                  | Field                                                                                                |
| -------------------------- | ---------------------------------------------------------------------------------------------------- |
| `UserPrincipal` (employee) | `employeeId` `Long`, `username` `String`, `role` `String`, `branchId` `Long` (nullable), `isAdmin()` |
| `MerchantPrincipal`        | `merchantId` `Long`, `username` `String`, `merchantCode` `String`                                    |

Kolom lain (nama, kode, FK lengkap, dsb.) ambil dari DDL.
