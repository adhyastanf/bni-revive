# 01 — BRD: Identitas Produk & Scope

> Konteks bisnis. Aturan detail ada di `02-BUSINESS-RULES.md`.

## A1. Identitas Produk

| Item        | Keterangan                                                                                                                                                              |
| ----------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Nama Produk | BNI REVIVE — QRIS Merchant Dormancy Monitoring & Reactivation System                                                                                                    |
| Jenis       | Sistem internal simulasi (bukan sistem produksi BNI, bukan pengganti wondr Merchant)                                                                                    |
| Alur utama  | Deteksi → Monitoring → Reaktivasi                                                                                                                                       |
| Pengguna    | Petugas Pembina Merchant (`OFFICER`), Supervisor Cabang (`SUPERVISOR`), Admin (`ADMIN`), IT Operations, **Merchant (portal simulasi)**                                  |
| Sumber data | Data transaksi QRIS simulasi (±1.250 merchant), bukan data aktual BNI                                                                                                   |
| Batasan     | Tidak ada payment gateway, QR generator, settlement, atau pemrosesan pembayaran sungguhan. **Simulasi barcode & transaksi tersedia untuk lab**                          |
| Autentikasi | **Login username + password (BCrypt)** untuk EMPLOYEE dan MERCHANT. Token = JWT (menggantikan mock token `employee_code`). RBAC + branch-level authorization diterapkan |
| Password    | BCrypt hashing untuk EMPLOYEE dan MERCHANT. Tidak pernah plaintext, tidak dikembalikan di response                                                                      |

## Batasan (Out of Scope)

Tidak ada: payment gateway, QR generator sungguhan, settlement, atau pemrosesan pembayaran / uang sungguhan. Barcode dan transaksi yang ada hanya simulasi untuk lab (BR-10).

## Disclaimer wajib saat presentasi

- Batas hari (30 / 60 / 90) adalah **usulan business rule simulasi ALP**, bukan kebijakan resmi BNI.
- "Dormant" = **tidak aktif secara transaksi**, bukan rekening dormant dan bukan QRIS diblokir.
- Barcode QRIS dan transaksi bersifat **simulasi**, bukan QR generator atau payment gateway.

## Fitur wajib (F1–F9)

| Kode | Fitur                                                   | Deskripsi singkat                                                                                                          |
| ---- | ------------------------------------------------------- | -------------------------------------------------------------------------------------------------------------------------- |
| F1   | Login RBAC (EMPLOYEE + MERCHANT)                        | Login username / password (BCrypt). Employee: role `ADMIN` / `OFFICER` / `SUPERVISOR` + `branchId`. Merchant: `merchantId` |
| F2   | Daftar & Detail Merchant                                | List paginated + filter + search; detail + histori transaksi + riwayat dormancy + follow-up terakhir                       |
| F3   | Daily Dormancy Checker + `JOB_LOG` + `DORMANCY_HISTORY` | Scheduled job klasifikasi harian, log eksekusi, riwayat perubahan status                                                   |
| F4   | Watchlist                                               | Merchant `DORMANT` prioritas + status follow-up + jadwal                                                                   |
| F5   | Follow-up Reaktivasi                                    | Form follow-up (reason, action, jadwal, status 6 nilai) + riwayat per merchant                                             |
| F6   | Dashboard Summary                                       | KPI, distribusi status, dormant per cabang, tren, status job terakhir                                                      |
| F7   | Registrasi Merchant Baru                                | `POST /api/merchants/register` (publik) → merchant `NEVER_ACTIVE` + akun login                                             |
| F8   | Portal Merchant (Simulasi)                              | Login merchant, profil, riwayat transaksi, generate QRIS simulasi, simulasi transaksi                                      |
| F9   | Simulasi Barcode & Transaksi (Lab)                      | String QRIS simulasi + insert `QRIS_TRANSACTION` (`SUCCESS` / `FAILED`)                                                    |

Fitur opsional (F10+) dikerjakan setelah bukti CP1–CP6 aman.

## A7. Business Value Metrics

| Indikator                               | Rumus / Definisi                                                 |
| --------------------------------------- | ---------------------------------------------------------------- |
| Active Merchant Rate                    | `ACTIVE` / total merchant                                        |
| Dormancy Rate                           | `DORMANT` / total merchant                                       |
| Reactivation Success Rate               | `COMPLETED` / (`COMPLETED` + `FAILED`). `CANCELLED` dikecualikan |
| Follow-up Completion Rate               | (`COMPLETED` + `FAILED`) / (total follow-up − `CANCELLED`)       |
| Cancellation Rate (opsional)            | `CANCELLED` / total follow-up                                    |
| Job Success Rate                        | `JOB_LOG` `SUCCESS` / total `JOB_LOG` (periode)                  |
| Transaction / Sales Volume (opsional)   | Agregasi `QRIS_TRANSACTION` `SUCCESS`                            |
| Registration Rate (opsional)            | Merchant baru registrasi / periode                               |
| Simulated Transaction Volume (opsional) | Agregasi transaksi simulasi (`SUCCESS` / `FAILED`)               |

Semua rate = `BigDecimal`, 4 desimal, `HALF_UP`, bernilai 0 jika denominator 0.

## Bagian template yang belum ada di dokumen sumber

A2, A3, A5, A6 tidak ikut di dokumen sumber. Tambahkan ke file ini kalau sudah ada.
