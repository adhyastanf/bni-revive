-- ============================================================
-- BNI REVIVE — SEED DATA TAHAP 1 (kasus khusus)
-- Jalankan setelah DDL final.
-- ============================================================



DECLARE
-- ID master
v_branch_pecenongan   branch.branch_id%TYPE;
    v_branch_bogor        branch.branch_id%TYPE;
    v_branch_kemenag      branch.branch_id%TYPE;
    v_branch_jakarta_kota branch.branch_id%TYPE;
    v_branch_menteng      branch.branch_id%TYPE;

    v_cat_fnb       merchant_category.category_id%TYPE;
    v_cat_retail    merchant_category.category_id%TYPE;
    v_cat_jasa      merchant_category.category_id%TYPE;
    v_cat_laundry   merchant_category.category_id%TYPE;
    v_cat_lainnya   merchant_category.category_id%TYPE;

    v_emp_admin1    employee.employee_id%TYPE;
    v_emp_admin2    employee.employee_id%TYPE;
    v_emp_admin3    employee.employee_id%TYPE;
    v_emp_officer1  employee.employee_id%TYPE;
    v_emp_officer2  employee.employee_id%TYPE;
    v_emp_officer3  employee.employee_id%TYPE;
    v_emp_officer4  employee.employee_id%TYPE;
    v_emp_sup1      employee.employee_id%TYPE;
    v_emp_sup2      employee.employee_id%TYPE;
    v_emp_sup3      employee.employee_id%TYPE;

    v_merchant_id   merchant.merchant_id%TYPE;
    v_job_id        job_log.job_log_id%TYPE;
    v_today         DATE := TRUNC(SYSDATE);

    -- Helper: buat merchant, return ID
    FUNCTION new_merchant(
        p_branch   NUMBER, p_category NUMBER, p_code VARCHAR2, p_name VARCHAR2,
        p_reg      DATE, p_addr VARCHAR2, p_phone VARCHAR2,
        p_status   VARCHAR2, p_last_succ TIMESTAMP,
        p_assigned NUMBER
    ) RETURN NUMBER IS
        v_id merchant.merchant_id%TYPE;
BEGIN
INSERT INTO merchant (branch_id, category_id, merchant_code, merchant_name,
                      registered_at, address, phone, merchant_status,
                      created_at, updated_at,
                      last_success_transaction_at, assigned_employee_id)
VALUES (p_branch, p_category, p_code, p_name,
        p_reg, p_addr, p_phone, p_status,
        SYSTIMESTAMP, SYSTIMESTAMP,
        p_last_succ, p_assigned)
    RETURNING merchant_id INTO v_id;
RETURN v_id;
END;

    -- Helper: insert transaksi
    PROCEDURE new_tx(
        p_merchant NUMBER, p_ref VARCHAR2, p_amount NUMBER,
        p_at TIMESTAMP, p_status VARCHAR2, p_channel VARCHAR2
    ) IS
BEGIN
INSERT INTO qris_transaction (merchant_id, transaction_ref, transaction_amount,
                              transaction_at, transaction_status, channel, created_at)
VALUES (p_merchant, p_ref, p_amount, p_at, p_status, p_channel, SYSTIMESTAMP);
END;

    -- Helper: insert dormancy history
    PROCEDURE new_dh(
        p_merchant NUMBER, p_eval TIMESTAMP, p_last_tx TIMESTAMP,
        p_days NUMBER, p_prev VARCHAR2, p_curr VARCHAR2, p_src VARCHAR2,
        p_job NUMBER
    ) IS
BEGIN
INSERT INTO dormancy_history (merchant_id, evaluated_at, last_transaction_at,
                              inactive_days, previous_status, current_status,
                              detection_source, created_at, job_log_id)
VALUES (p_merchant, p_eval, p_last_tx, p_days, p_prev, p_curr, p_src,
        SYSTIMESTAMP, p_job);
END;

    -- Helper: insert reactivation
    PROCEDURE new_reac(
        p_merchant NUMBER, p_emp NUMBER, p_reason VARCHAR2, p_action VARCHAR2,
        p_followup DATE, p_status VARCHAR2, p_completed DATE, p_notes VARCHAR2,
        p_created TIMESTAMP
    ) IS
BEGIN
INSERT INTO reactivation (merchant_id, employee_id, inactive_reason, action_taken,
                          follow_up_at, status, completed_at, notes,
                          created_at, updated_at)
VALUES (p_merchant, p_emp, p_reason, p_action,
        p_followup, p_status, p_completed, p_notes,
        p_created, p_created);
END;

BEGIN
    -- =========================================================
    -- 0. BRANCH
    -- =========================================================
INSERT INTO branch (branch_code, branch_name, city, address, created_at, updated_at)
VALUES ('PCN', 'Pecenongan', 'Jakarta', 'Jl. Pecenongan Raya No.1', SYSTIMESTAMP, SYSTIMESTAMP)
    RETURNING branch_id INTO v_branch_pecenongan;

INSERT INTO branch (branch_code, branch_name, city, address, created_at, updated_at)
VALUES ('BGR', 'Bogor', 'Bogor', 'Jl. Pajajaran No.10', SYSTIMESTAMP, SYSTIMESTAMP)
    RETURNING branch_id INTO v_branch_bogor;

INSERT INTO branch (branch_code, branch_name, city, address, created_at, updated_at)
VALUES ('KMG', 'Kemenag', 'Jakarta', 'Jl. Kemenag Raya No.5', SYSTIMESTAMP, SYSTIMESTAMP)
    RETURNING branch_id INTO v_branch_kemenag;

INSERT INTO branch (branch_code, branch_name, city, address, created_at, updated_at)
VALUES ('JKT', 'Jakarta Kota', 'Jakarta', 'Jl. Kota Tua No.2', SYSTIMESTAMP, SYSTIMESTAMP)
    RETURNING branch_id INTO v_branch_jakarta_kota;

INSERT INTO branch (branch_code, branch_name, city, address, created_at, updated_at)
VALUES ('MTG', 'Menteng', 'Jakarta', 'Jl. Menteng Raya No.8', SYSTIMESTAMP, SYSTIMESTAMP)
    RETURNING branch_id INTO v_branch_menteng;

-- =========================================================
-- 1. MERCHANT_CATEGORY
-- =========================================================
INSERT INTO merchant_category (category_code, category_name, description, created_at, updated_at)
VALUES ('FNB', 'Food & Beverage', 'Restoran, kafe, warung', SYSTIMESTAMP, SYSTIMESTAMP)
    RETURNING category_id INTO v_cat_fnb;

INSERT INTO merchant_category (category_code, category_name, description, created_at, updated_at)
VALUES ('RTL', 'Retail', 'Toko kelontong, minimarket', SYSTIMESTAMP, SYSTIMESTAMP)
    RETURNING category_id INTO v_cat_retail;

INSERT INTO merchant_category (category_code, category_name, description, created_at, updated_at)
VALUES ('JSA', 'Jasa', 'Salon, bengkel, servis', SYSTIMESTAMP, SYSTIMESTAMP)
    RETURNING category_id INTO v_cat_jasa;

INSERT INTO merchant_category (category_code, category_name, description, created_at, updated_at)
VALUES ('LDR', 'Laundry', 'Laundry kiloan & satuan', SYSTIMESTAMP, SYSTIMESTAMP)
    RETURNING category_id INTO v_cat_laundry;

INSERT INTO merchant_category (category_code, category_name, description, created_at, updated_at)
VALUES ('OTH', 'Lainnya', 'Kategori lain', SYSTIMESTAMP, SYSTIMESTAMP)
    RETURNING category_id INTO v_cat_lainnya;

-- =========================================================
-- 2. EMPLOYEE (tanpa password_hash)
-- =========================================================
INSERT INTO employee (branch_id, employee_code, employee_name, email, phone, role_name, is_active, created_at, updated_at)
VALUES (v_branch_pecenongan, 'ADM001', 'Admin Pusat', 'admin@bni.co.id', '0811000001', 'ADMIN', 'Y', SYSTIMESTAMP, SYSTIMESTAMP)
    RETURNING employee_id INTO v_emp_admin1;
INSERT INTO employee (branch_id, employee_code, employee_name, email, phone, role_name, is_active, created_at, updated_at)
VALUES (v_branch_bogor, 'ADM002', 'Admin Bogor', 'admin.bogor@bni.co.id', '0811000002', 'ADMIN', 'Y', SYSTIMESTAMP, SYSTIMESTAMP)
    RETURNING employee_id INTO v_emp_admin2;
INSERT INTO employee (branch_id, employee_code, employee_name, email, phone, role_name, is_active, created_at, updated_at)
VALUES (v_branch_menteng, 'ADM003', 'Admin Menteng', 'admin.menteng@bni.co.id', '0811000003', 'ADMIN', 'Y', SYSTIMESTAMP, SYSTIMESTAMP)
    RETURNING employee_id INTO v_emp_admin3;

INSERT INTO employee (branch_id, employee_code, employee_name, email, phone, role_name, is_active, created_at, updated_at)
VALUES (v_branch_pecenongan, 'OFF001', 'Budi Santoso', 'budi@bni.co.id', '0812000001', 'OFFICER', 'Y', SYSTIMESTAMP, SYSTIMESTAMP)
    RETURNING employee_id INTO v_emp_officer1;
INSERT INTO employee (branch_id, employee_code, employee_name, email, phone, role_name, is_active, created_at, updated_at)
VALUES (v_branch_bogor, 'OFF002', 'Siti Rahayu', 'siti@bni.co.id', '0812000002', 'OFFICER', 'Y', SYSTIMESTAMP, SYSTIMESTAMP)
    RETURNING employee_id INTO v_emp_officer2;
INSERT INTO employee (branch_id, employee_code, employee_name, email, phone, role_name, is_active, created_at, updated_at)
VALUES (v_branch_kemenag, 'OFF003', 'Agus Wijaya', 'agus@bni.co.id', '0812000003', 'OFFICER', 'Y', SYSTIMESTAMP, SYSTIMESTAMP)
    RETURNING employee_id INTO v_emp_officer3;
INSERT INTO employee (branch_id, employee_code, employee_name, email, phone, role_name, is_active, created_at, updated_at)
VALUES (v_branch_menteng, 'OFF004', 'Dewi Lestari', 'dewi@bni.co.id', '0812000004', 'OFFICER', 'Y', SYSTIMESTAMP, SYSTIMESTAMP)
    RETURNING employee_id INTO v_emp_officer4;

INSERT INTO employee (branch_id, employee_code, employee_name, email, phone, role_name, is_active, created_at, updated_at)
VALUES (v_branch_pecenongan, 'SUP001', 'Hendra Gunawan', 'hendra@bni.co.id', '0813000001', 'SUPERVISOR', 'Y', SYSTIMESTAMP, SYSTIMESTAMP)
    RETURNING employee_id INTO v_emp_sup1;
INSERT INTO employee (branch_id, employee_code, employee_name, email, phone, role_name, is_active, created_at, updated_at)
VALUES (v_branch_bogor, 'SUP002', 'Rina Marlina', 'rina@bni.co.id', '0813000002', 'SUPERVISOR', 'Y', SYSTIMESTAMP, SYSTIMESTAMP)
    RETURNING employee_id INTO v_emp_sup2;
INSERT INTO employee (branch_id, employee_code, employee_name, email, phone, role_name, is_active, created_at, updated_at)
VALUES (v_branch_menteng, 'SUP003', 'Fajar Nugroho', 'fajar@bni.co.id', '0813000003', 'SUPERVISOR', 'Y', SYSTIMESTAMP, SYSTIMESTAMP)
    RETURNING employee_id INTO v_emp_sup3;

-- =========================================================
-- 3. JOB_LOG (riwayat job untuk traceability)
-- =========================================================
INSERT INTO job_log (job_name, started_at, finished_at, execution_status,
                     processed_count, error_count, error_message,
                     created_at, duration_ms, triggered_by)
VALUES ('DAILY_DORMANCY_CHECKER', SYSTIMESTAMP - 30, SYSTIMESTAMP - 30 + INTERVAL '4' SECOND,
        'SUCCESS', 1250, 0, NULL, SYSTIMESTAMP, 4000, 'SCHEDULER')
    RETURNING job_log_id INTO v_job_id;

INSERT INTO job_log (job_name, started_at, finished_at, execution_status,
                     processed_count, error_count, error_message,
                     created_at, duration_ms, triggered_by)
VALUES ('DAILY_DORMANCY_CHECKER', SYSTIMESTAMP - 1, SYSTIMESTAMP - 1 + INTERVAL '5' SECOND,
        'SUCCESS', 1250, 0, NULL, SYSTIMESTAMP, 5000, 'SCHEDULER');

-- (job_id terakhir dipakai untuk dormancy_history)

-- =========================================================
-- 4. MERCHANT KASUS KHUSUS
-- =========================================================

-- ---------- C1: ACTIVE (4 merchant) ----------
v_merchant_id := new_merchant(v_branch_pecenongan, v_cat_fnb, 'MRC-001', 'Warung Kopi Nusantara',
        v_today - 200, 'Jl. Pecenongan 10', '081211110001', 'ACTIVE',
        SYSTIMESTAMP - INTERVAL '5' DAY, v_emp_officer1);
    new_tx(v_merchant_id, 'TX-001-1', 50000, SYSTIMESTAMP - INTERVAL '5' DAY, 'SUCCESS', 'QRIS');
    new_tx(v_merchant_id, 'TX-001-2', 75000, SYSTIMESTAMP - INTERVAL '3' DAY, 'SUCCESS', 'QRIS');
    new_tx(v_merchant_id, 'TX-001-3', 30000, SYSTIMESTAMP - INTERVAL '1' DAY, 'SUCCESS', 'QRIS');

    v_merchant_id := new_merchant(v_branch_bogor, v_cat_retail, 'MRC-002', 'Toko Makmur',
        v_today - 150, 'Jl. Pajajaran 20', '081211110002', 'ACTIVE',
        SYSTIMESTAMP - INTERVAL '10' DAY, v_emp_officer2);
    new_tx(v_merchant_id, 'TX-002-1', 120000, SYSTIMESTAMP - INTERVAL '10' DAY, 'SUCCESS', 'QRIS');

    v_merchant_id := new_merchant(v_branch_kemenag, v_cat_jasa, 'MRC-003', 'Salon Cantik',
        v_today - 100, 'Jl. Kemenag 5', '081211110003', 'ACTIVE',
        SYSTIMESTAMP - INTERVAL '2' DAY, v_emp_officer3);
    new_tx(v_merchant_id, 'TX-003-1', 200000, SYSTIMESTAMP - INTERVAL '2' DAY, 'SUCCESS', 'QRIS');

    v_merchant_id := new_merchant(v_branch_menteng, v_cat_laundry, 'MRC-004', 'Laundry Bersih',
        v_today - 80, 'Jl. Menteng 8', '081211110004', 'ACTIVE',
        SYSTIMESTAMP - INTERVAL '1' DAY, v_emp_officer4);
    new_tx(v_merchant_id, 'TX-004-1', 40000, SYSTIMESTAMP - INTERVAL '1' DAY, 'SUCCESS', 'QRIS');

    -- ---------- C2: AT_RISK (3 merchant, boundary 30 & 59) ----------
    v_merchant_id := new_merchant(v_branch_pecenongan, v_cat_fnb, 'MRC-010', 'Kafe Sudut',
        v_today - 200, 'Jl. Pecenongan 11', '081211110010', 'AT_RISK',
        SYSTIMESTAMP - INTERVAL '30' DAY, v_emp_officer1);
    new_tx(v_merchant_id, 'TX-010-1', 60000, SYSTIMESTAMP - INTERVAL '30' DAY, 'SUCCESS', 'QRIS');

    v_merchant_id := new_merchant(v_branch_bogor, v_cat_retail, 'MRC-011', 'Toko Sembako Jaya',
        v_today - 180, 'Jl. Pajajaran 30', '081211110011', 'AT_RISK',
        SYSTIMESTAMP - INTERVAL '45' DAY, v_emp_officer2);
    new_tx(v_merchant_id, 'TX-011-1', 90000, SYSTIMESTAMP - INTERVAL '45' DAY, 'SUCCESS', 'QRIS');

    v_merchant_id := new_merchant(v_branch_kemenag, v_cat_fnb, 'MRC-012', 'Warung Makan Bu Tini',
        v_today - 170, 'Jl. Kemenag 12', '081211110012', 'AT_RISK',
        SYSTIMESTAMP - INTERVAL '59' DAY, v_emp_officer3);
    new_tx(v_merchant_id, 'TX-012-1', 45000, SYSTIMESTAMP - INTERVAL '59' DAY, 'SUCCESS', 'QRIS');

    -- ---------- C3: INACTIVE (3 merchant, boundary 60 & 89) ----------
    v_merchant_id := new_merchant(v_branch_menteng, v_cat_jasa, 'MRC-020', 'Bengkel Motor Sejahtera',
        v_today - 250, 'Jl. Menteng 20', '081211110020', 'INACTIVE',
        SYSTIMESTAMP - INTERVAL '60' DAY, v_emp_officer4);
    new_tx(v_merchant_id, 'TX-020-1', 150000, SYSTIMESTAMP - INTERVAL '60' DAY, 'SUCCESS', 'QRIS');

    v_merchant_id := new_merchant(v_branch_pecenongan, v_cat_retail, 'MRC-021', 'Toko Kelontong Pak Budi',
        v_today - 300, 'Jl. Pecenongan 21', '081211110021', 'INACTIVE',
        SYSTIMESTAMP - INTERVAL '75' DAY, v_emp_officer1);
    new_tx(v_merchant_id, 'TX-021-1', 30000, SYSTIMESTAMP - INTERVAL '75' DAY, 'SUCCESS', 'QRIS');

    v_merchant_id := new_merchant(v_branch_bogor, v_cat_laundry, 'MRC-022', 'Laundry Kilat',
        v_today - 280, 'Jl. Pajajaran 40', '081211110022', 'INACTIVE',
        SYSTIMESTAMP - INTERVAL '89' DAY, v_emp_officer2);
    new_tx(v_merchant_id, 'TX-022-1', 25000, SYSTIMESTAMP - INTERVAL '89' DAY, 'SUCCESS', 'QRIS');

    -- ---------- C4: DORMANT baseline (4 merchant, boundary 90) ----------
    v_merchant_id := new_merchant(v_branch_pecenongan, v_cat_fnb, 'MRC-030', 'Kopi Nusantara',
        v_today - 400, 'Jl. Pecenongan 30', '081211110030', 'DORMANT',
        SYSTIMESTAMP - INTERVAL '90' DAY, v_emp_officer1);
    new_tx(v_merchant_id, 'TX-030-1', 50000, SYSTIMESTAMP - INTERVAL '90' DAY, 'SUCCESS', 'QRIS');
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '1' DAY, SYSTIMESTAMP - INTERVAL '90' DAY,
           90, 'INACTIVE', 'DORMANT', 'SCHEDULER', v_job_id);

    v_merchant_id := new_merchant(v_branch_bogor, v_cat_retail, 'MRC-031', 'Toko Makmur Jaya',
        v_today - 400, 'Jl. Pajajaran 50', '081211110031', 'DORMANT',
        SYSTIMESTAMP - INTERVAL '112' DAY, v_emp_officer2);
    new_tx(v_merchant_id, 'TX-031-1', 80000, SYSTIMESTAMP - INTERVAL '112' DAY, 'SUCCESS', 'QRIS');
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '1' DAY, SYSTIMESTAMP - INTERVAL '112' DAY,
           112, 'INACTIVE', 'DORMANT', 'SCHEDULER', v_job_id);

    v_merchant_id := new_merchant(v_branch_kemenag, v_cat_fnb, 'MRC-032', 'Warung Berkah',
        v_today - 400, 'Jl. Kemenag 30', '081211110032', 'DORMANT',
        SYSTIMESTAMP - INTERVAL '98' DAY, v_emp_officer3);
    new_tx(v_merchant_id, 'TX-032-1', 35000, SYSTIMESTAMP - INTERVAL '98' DAY, 'SUCCESS', 'QRIS');
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '1' DAY, SYSTIMESTAMP - INTERVAL '98' DAY,
           98, 'INACTIVE', 'DORMANT', 'SCHEDULER', v_job_id);

    v_merchant_id := new_merchant(v_branch_menteng, v_cat_laundry, 'MRC-033', 'Laundry Jaya',
        v_today - 400, 'Jl. Menteng 30', '081211110033', 'DORMANT',
        SYSTIMESTAMP - INTERVAL '125' DAY, v_emp_officer4);
    new_tx(v_merchant_id, 'TX-033-1', 22000, SYSTIMESTAMP - INTERVAL '125' DAY, 'SUCCESS', 'QRIS');
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '1' DAY, SYSTIMESTAMP - INTERVAL '125' DAY,
           125, 'INACTIVE', 'DORMANT', 'SCHEDULER', v_job_id);

    -- ---------- C5: NEVER_ACTIVE (3 merchant) ----------
    v_merchant_id := new_merchant(v_branch_pecenongan, v_cat_retail, 'MRC-040', 'Toko Baru Buka',
        v_today - 60, 'Jl. Pecenongan 40', '081211110040', 'NEVER_ACTIVE', NULL, v_emp_officer1);
    -- tidak ada transaksi

    v_merchant_id := new_merchant(v_branch_bogor, v_cat_fnb, 'MRC-041', 'Depot Air Minum',
        v_today - 45, 'Jl. Pajajaran 60', '081211110041', 'NEVER_ACTIVE', NULL, v_emp_officer2);
    -- tidak ada transaksi

    v_merchant_id := new_merchant(v_branch_menteng, v_cat_jasa, 'MRC-042', 'Servis AC Baru',
        v_today - 30, 'Jl. Menteng 40', '081211110042', 'NEVER_ACTIVE', NULL, v_emp_officer4);
    -- tidak ada transaksi

    -- ---------- C6: NEVER_ACTIVE tapi punya FAILED/PENDING (2 merchant) ----------
    v_merchant_id := new_merchant(v_branch_kemenag, v_cat_fnb, 'MRC-050', 'Warung Gagal Transaksi',
        v_today - 70, 'Jl. Kemenag 40', '081211110050', 'NEVER_ACTIVE', NULL, v_emp_officer3);
    new_tx(v_merchant_id, 'TX-050-1', 40000, SYSTIMESTAMP - INTERVAL '10' DAY, 'FAILED', 'QRIS');
    new_tx(v_merchant_id, 'TX-050-2', 55000, SYSTIMESTAMP - INTERVAL '5' DAY, 'PENDING', 'QRIS');

    v_merchant_id := new_merchant(v_branch_pecenongan, v_cat_retail, 'MRC-051', 'Toko Belum Sukses',
        v_today - 80, 'Jl. Pecenongan 50', '081211110051', 'NEVER_ACTIVE', NULL, v_emp_officer1);
    new_tx(v_merchant_id, 'TX-051-1', 10000, SYSTIMESTAMP - INTERVAL '20' DAY, 'FAILED', 'QRIS');

    -- ---------- C7: DORMANT + follow-up PENDING (2) ----------
    v_merchant_id := new_merchant(v_branch_bogor, v_cat_retail, 'MRC-060', 'Toko Pending Followup',
        v_today - 300, 'Jl. Pajajaran 70', '081211110060', 'DORMANT',
        SYSTIMESTAMP - INTERVAL '100' DAY, v_emp_officer2);
    new_tx(v_merchant_id, 'TX-060-1', 50000, SYSTIMESTAMP - INTERVAL '100' DAY, 'SUCCESS', 'QRIS');
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '1' DAY, SYSTIMESTAMP - INTERVAL '100' DAY,
           100, 'INACTIVE', 'DORMANT', 'SCHEDULER', v_job_id);
    new_reac(v_merchant_id, v_emp_officer2, 'Lebih sering terima tunai', 'Telepon & edukasi QRIS',
             v_today + 3, 'PENDING', NULL, NULL, SYSTIMESTAMP - INTERVAL '2' DAY);

    v_merchant_id := new_merchant(v_branch_kemenag, v_cat_fnb, 'MRC-061', 'Warung Pending Followup',
        v_today - 300, 'Jl. Kemenag 50', '081211110061', 'DORMANT',
        SYSTIMESTAMP - INTERVAL '95' DAY, v_emp_officer3);
    new_tx(v_merchant_id, 'TX-061-1', 45000, SYSTIMESTAMP - INTERVAL '95' DAY, 'SUCCESS', 'QRIS');
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '1' DAY, SYSTIMESTAMP - INTERVAL '95' DAY,
           95, 'INACTIVE', 'DORMANT', 'SCHEDULER', v_job_id);
    new_reac(v_merchant_id, v_emp_officer3, 'Belum paham QRIS', 'Kirim brosur',
             v_today + 5, 'PENDING', NULL, NULL, SYSTIMESTAMP - INTERVAL '1' DAY);

    -- ---------- C8: DORMANT + CONTACTED (2) ----------
    v_merchant_id := new_merchant(v_branch_menteng, v_cat_jasa, 'MRC-062', 'Salon Contacted',
        v_today - 300, 'Jl. Menteng 50', '081211110062', 'DORMANT',
        SYSTIMESTAMP - INTERVAL '105' DAY, v_emp_officer4);
    new_tx(v_merchant_id, 'TX-062-1', 70000, SYSTIMESTAMP - INTERVAL '105' DAY, 'SUCCESS', 'QRIS');
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '1' DAY, SYSTIMESTAMP - INTERVAL '105' DAY,
           105, 'INACTIVE', 'DORMANT', 'SCHEDULER', v_job_id);
    new_reac(v_merchant_id, v_emp_officer4, 'Pakai QRIS bank lain', 'Hubungi via WA',
             v_today + 2, 'CONTACTED', NULL, 'Sudah WA, belum respon', SYSTIMESTAMP - INTERVAL '3' DAY);

    v_merchant_id := new_merchant(v_branch_pecenongan, v_cat_laundry, 'MRC-063', 'Laundry Contacted',
        v_today - 300, 'Jl. Pecenongan 60', '081211110063', 'DORMANT',
        SYSTIMESTAMP - INTERVAL '115' DAY, v_emp_officer1);
    new_tx(v_merchant_id, 'TX-063-1', 30000, SYSTIMESTAMP - INTERVAL '115' DAY, 'SUCCESS', 'QRIS');
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '1' DAY, SYSTIMESTAMP - INTERVAL '115' DAY,
           115, 'INACTIVE', 'DORMANT', 'SCHEDULER', v_job_id);
    new_reac(v_merchant_id, v_emp_officer1, 'Kendala teknis QRIS', 'Bantu setting ulang',
             v_today + 1, 'CONTACTED', NULL, NULL, SYSTIMESTAMP - INTERVAL '4' DAY);

    -- ---------- C9: DORMANT + SCHEDULED (2) ----------
    v_merchant_id := new_merchant(v_branch_bogor, v_cat_fnb, 'MRC-064', 'Resto Scheduled',
        v_today - 300, 'Jl. Pajajaran 80', '081211110064', 'DORMANT',
        SYSTIMESTAMP - INTERVAL '120' DAY, v_emp_officer2);
    new_tx(v_merchant_id, 'TX-064-1', 90000, SYSTIMESTAMP - INTERVAL '120' DAY, 'SUCCESS', 'QRIS');
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '1' DAY, SYSTIMESTAMP - INTERVAL '120' DAY,
           120, 'INACTIVE', 'DORMANT', 'SCHEDULER', v_job_id);
    new_reac(v_merchant_id, v_emp_officer2, 'Usaha tutup sementara', 'Jadwalkan kunjungan',
             v_today + 7, 'SCHEDULED', NULL, 'Kunjungan minggu depan', SYSTIMESTAMP - INTERVAL '5' DAY);

    v_merchant_id := new_merchant(v_branch_kemenag, v_cat_retail, 'MRC-065', 'Toko Scheduled',
        v_today - 300, 'Jl. Kemenag 60', '081211110065', 'DORMANT',
        SYSTIMESTAMP - INTERVAL '110' DAY, v_emp_officer3);
    new_tx(v_merchant_id, 'TX-065-1', 55000, SYSTIMESTAMP - INTERVAL '110' DAY, 'SUCCESS', 'QRIS');
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '1' DAY, SYSTIMESTAMP - INTERVAL '110' DAY,
           110, 'INACTIVE', 'DORMANT', 'SCHEDULER', v_job_id);
    new_reac(v_merchant_id, v_emp_officer3, 'Kendala settlement', 'Jadwalkan training',
             v_today + 4, 'SCHEDULED', NULL, NULL, SYSTIMESTAMP - INTERVAL '3' DAY);

    -- ---------- C10: DORMANT + COMPLETED (2) ----------
    v_merchant_id := new_merchant(v_branch_menteng, v_cat_laundry, 'MRC-066', 'Laundry Completed',
        v_today - 300, 'Jl. Menteng 60', '081211110066', 'DORMANT',
        SYSTIMESTAMP - INTERVAL '130' DAY, v_emp_officer4);
    new_tx(v_merchant_id, 'TX-066-1', 25000, SYSTIMESTAMP - INTERVAL '130' DAY, 'SUCCESS', 'QRIS');
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '1' DAY, SYSTIMESTAMP - INTERVAL '130' DAY,
           130, 'INACTIVE', 'DORMANT', 'SCHEDULER', v_job_id);
    new_reac(v_merchant_id, v_emp_officer4, 'Lebih sering terima tunai', 'Edukasi & bantu pasang QRIS baru',
             v_today - 10, 'COMPLETED', v_today - 5, 'Berhasil reaktivasi', SYSTIMESTAMP - INTERVAL '20' DAY);

    v_merchant_id := new_merchant(v_branch_pecenongan, v_cat_fnb, 'MRC-067', 'Warung Completed',
        v_today - 300, 'Jl. Pecenongan 70', '081211110067', 'DORMANT',
        SYSTIMESTAMP - INTERVAL '140' DAY, v_emp_officer1);
    new_tx(v_merchant_id, 'TX-067-1', 40000, SYSTIMESTAMP - INTERVAL '140' DAY, 'SUCCESS', 'QRIS');
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '1' DAY, SYSTIMESTAMP - INTERVAL '140' DAY,
           140, 'INACTIVE', 'DORMANT', 'SCHEDULER', v_job_id);
    new_reac(v_merchant_id, v_emp_officer1, 'Belum paham QRIS', 'Training ulang',
             v_today - 8, 'COMPLETED', v_today - 3, 'Sudah transaksi lagi', SYSTIMESTAMP - INTERVAL '15' DAY);

    -- ---------- C11: DORMANT + FAILED (2) ----------
    v_merchant_id := new_merchant(v_branch_bogor, v_cat_retail, 'MRC-068', 'Toko Failed',
        v_today - 300, 'Jl. Pajajaran 90', '081211110068', 'DORMANT',
        SYSTIMESTAMP - INTERVAL '150' DAY, v_emp_officer2);
    new_tx(v_merchant_id, 'TX-068-1', 60000, SYSTIMESTAMP - INTERVAL '150' DAY, 'SUCCESS', 'QRIS');
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '1' DAY, SYSTIMESTAMP - INTERVAL '150' DAY,
           150, 'INACTIVE', 'DORMANT', 'SCHEDULER', v_job_id);
    new_reac(v_merchant_id, v_emp_officer2, 'Usaha tutup', 'Kunjungan langsung',
             v_today - 20, 'FAILED', NULL, 'Usaha sudah tutup permanen', SYSTIMESTAMP - INTERVAL '30' DAY);

    v_merchant_id := new_merchant(v_branch_kemenag, v_cat_jasa, 'MRC-069', 'Servis Failed',
        v_today - 300, 'Jl. Kemenag 70', '081211110069', 'DORMANT',
        SYSTIMESTAMP - INTERVAL '160' DAY, v_emp_officer3);
    new_tx(v_merchant_id, 'TX-069-1', 85000, SYSTIMESTAMP - INTERVAL '160' DAY, 'SUCCESS', 'QRIS');
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '1' DAY, SYSTIMESTAMP - INTERVAL '160' DAY,
           160, 'INACTIVE', 'DORMANT', 'SCHEDULER', v_job_id);
    new_reac(v_merchant_id, v_emp_officer3, 'Pakai QRIS bank lain', 'Tawarkan insentif',
             v_today - 15, 'FAILED', NULL, 'Merchant tetap pakai bank lain', SYSTIMESTAMP - INTERVAL '25' DAY);

    -- ---------- C12: DORMANT + CANCELLED (2) ----------
    v_merchant_id := new_merchant(v_branch_menteng, v_cat_fnb, 'MRC-070', 'Kafe Cancelled',
        v_today - 300, 'Jl. Menteng 70', '081211110070', 'DORMANT',
        SYSTIMESTAMP - INTERVAL '170' DAY, v_emp_officer4);
    new_tx(v_merchant_id, 'TX-070-1', 55000, SYSTIMESTAMP - INTERVAL '170' DAY, 'SUCCESS', 'QRIS');
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '1' DAY, SYSTIMESTAMP - INTERVAL '170' DAY,
           170, 'INACTIVE', 'DORMANT', 'SCHEDULER', v_job_id);
    new_reac(v_merchant_id, v_emp_officer4, 'Data duplikat', 'Batal follow-up',
             v_today - 10, 'CANCELLED', NULL, 'Merchant duplikat dengan MRC-030', SYSTIMESTAMP - INTERVAL '12' DAY);

    v_merchant_id := new_merchant(v_branch_pecenongan, v_cat_retail, 'MRC-071', 'Toko Cancelled',
        v_today - 300, 'Jl. Pecenongan 80', '081211110071', 'DORMANT',
        SYSTIMESTAMP - INTERVAL '180' DAY, v_emp_officer1);
    new_tx(v_merchant_id, 'TX-071-1', 30000, SYSTIMESTAMP - INTERVAL '180' DAY, 'SUCCESS', 'QRIS');
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '1' DAY, SYSTIMESTAMP - INTERVAL '180' DAY,
           180, 'INACTIVE', 'DORMANT', 'SCHEDULER', v_job_id);
    new_reac(v_merchant_id, v_emp_officer1, 'Sudah aktif sendiri', 'Batal follow-up',
             v_today - 5, 'CANCELLED', NULL, 'Merchant sudah transaksi lagi', SYSTIMESTAMP - INTERVAL '7' DAY);

    -- ---------- C13: SIKLUS GANDA — COMPLETED lama, DORMANT lagi, belum follow-up baru ----------
    -- Siklus 1: dormant lama, follow-up COMPLETED
    -- Merchant aktif lagi (ada transaksi)
    -- Siklus 2: dormant lagi, BELUM ada follow-up
    v_merchant_id := new_merchant(v_branch_bogor, v_cat_laundry, 'MRC-080', 'Laundry Siklus Ganda',
        v_today - 500, 'Jl. Pajajaran 100', '081211110080', 'DORMANT',
        SYSTIMESTAMP - INTERVAL '95' DAY, v_emp_officer2);
    -- transaksi lama (siklus 1)
    new_tx(v_merchant_id, 'TX-080-1', 20000, SYSTIMESTAMP - INTERVAL '400' DAY, 'SUCCESS', 'QRIS');
    -- transaksi baru setelah reaktivasi siklus 1 (siklus 2)
    new_tx(v_merchant_id, 'TX-080-2', 30000, SYSTIMESTAMP - INTERVAL '95' DAY, 'SUCCESS', 'QRIS');
    -- history: siklus 1 dormant
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '380' DAY, SYSTIMESTAMP - INTERVAL '400' DAY,
           20, 'INACTIVE', 'DORMANT', 'SCHEDULER', v_job_id);
    -- history: reaktivasi siklus 1 (aktif lagi)
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '370' DAY, SYSTIMESTAMP - INTERVAL '400' DAY,
           30, 'DORMANT', 'ACTIVE', 'SCHEDULER', v_job_id);
    -- history: siklus 2 dormant (terbaru)
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '1' DAY, SYSTIMESTAMP - INTERVAL '95' DAY,
           95, 'ACTIVE', 'DORMANT', 'SCHEDULER', v_job_id);
    -- follow-up COMPLETED dari siklus 1 (lama)
    new_reac(v_merchant_id, v_emp_officer2, 'Lebih sering terima tunai', 'Edukasi QRIS',
             v_today - 375, 'COMPLETED', v_today - 372, 'Berhasil siklus 1', SYSTIMESTAMP - INTERVAL '375' DAY);
    -- TIDAK ada follow-up untuk siklus 2 → harus muncul sebagai PENDING

    -- C13 kedua
    v_merchant_id := new_merchant(v_branch_kemenag, v_cat_fnb, 'MRC-081', 'Warung Siklus Ganda',
        v_today - 500, 'Jl. Kemenag 80', '081211110081', 'DORMANT',
        SYSTIMESTAMP - INTERVAL '100' DAY, v_emp_officer3);
    new_tx(v_merchant_id, 'TX-081-1', 35000, SYSTIMESTAMP - INTERVAL '450' DAY, 'SUCCESS', 'QRIS');
    new_tx(v_merchant_id, 'TX-081-2', 45000, SYSTIMESTAMP - INTERVAL '100' DAY, 'SUCCESS', 'QRIS');
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '430' DAY, SYSTIMESTAMP - INTERVAL '450' DAY,
           20, 'INACTIVE', 'DORMANT', 'SCHEDULER', v_job_id);
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '420' DAY, SYSTIMESTAMP - INTERVAL '450' DAY,
           30, 'DORMANT', 'ACTIVE', 'SCHEDULER', v_job_id);
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '1' DAY, SYSTIMESTAMP - INTERVAL '100' DAY,
           100, 'ACTIVE', 'DORMANT', 'SCHEDULER', v_job_id);
    new_reac(v_merchant_id, v_emp_officer3, 'Belum paham QRIS', 'Training',
             v_today - 425, 'COMPLETED', v_today - 422, 'Berhasil siklus 1', SYSTIMESTAMP - INTERVAL '425' DAY);

    -- ---------- C14: SIKLUS GANDA dengan follow-up PENDING di siklus 2 (1) ----------
    v_merchant_id := new_merchant(v_branch_menteng, v_cat_jasa, 'MRC-082', 'Salon Siklus Baru',
        v_today - 500, 'Jl. Menteng 80', '081211110082', 'DORMANT',
        SYSTIMESTAMP - INTERVAL '92' DAY, v_emp_officer4);
    new_tx(v_merchant_id, 'TX-082-1', 40000, SYSTIMESTAMP - INTERVAL '420' DAY, 'SUCCESS', 'QRIS');
    new_tx(v_merchant_id, 'TX-082-2', 50000, SYSTIMESTAMP - INTERVAL '92' DAY, 'SUCCESS', 'QRIS');
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '400' DAY, SYSTIMESTAMP - INTERVAL '420' DAY,
           20, 'INACTIVE', 'DORMANT', 'SCHEDULER', v_job_id);
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '390' DAY, SYSTIMESTAMP - INTERVAL '420' DAY,
           30, 'DORMANT', 'ACTIVE', 'SCHEDULER', v_job_id);
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '1' DAY, SYSTIMESTAMP - INTERVAL '92' DAY,
           92, 'ACTIVE', 'DORMANT', 'SCHEDULER', v_job_id);
    new_reac(v_merchant_id, v_emp_officer4, 'Usaha tutup sementara', 'Kunjungan',
             v_today - 395, 'COMPLETED', v_today - 392, 'Siklus 1 berhasil', SYSTIMESTAMP - INTERVAL '395' DAY);
    -- follow-up PENDING di siklus 2 (baru)
    new_reac(v_merchant_id, v_emp_officer4, 'Kendala teknis QRIS', 'Cek perangkat',
             v_today + 2, 'PENDING', NULL, NULL, SYSTIMESTAMP - INTERVAL '2' DAY);

    -- ---------- C15: DORMANT tanpa assigned employee (2) ----------
    v_merchant_id := new_merchant(v_branch_pecenongan, v_cat_fnb, 'MRC-090', 'Warung Tanpa Petugas',
        v_today - 300, 'Jl. Pecenongan 90', '081211110090', 'DORMANT',
        SYSTIMESTAMP - INTERVAL '100' DAY, NULL);
    new_tx(v_merchant_id, 'TX-090-1', 30000, SYSTIMESTAMP - INTERVAL '100' DAY, 'SUCCESS', 'QRIS');
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '1' DAY, SYSTIMESTAMP - INTERVAL '100' DAY,
           100, 'INACTIVE', 'DORMANT', 'SCHEDULER', v_job_id);

    v_merchant_id := new_merchant(v_branch_bogor, v_cat_retail, 'MRC-091', 'Toko Tanpa Petugas',
        v_today - 300, 'Jl. Pajajaran 110', '081211110091', 'DORMANT',
        SYSTIMESTAMP - INTERVAL '105' DAY, NULL);
    new_tx(v_merchant_id, 'TX-091-1', 40000, SYSTIMESTAMP - INTERVAL '105' DAY, 'SUCCESS', 'QRIS');
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '1' DAY, SYSTIMESTAMP - INTERVAL '105' DAY,
           105, 'INACTIVE', 'DORMANT', 'SCHEDULER', v_job_id);

    -- ---------- C16: DORMANT dengan assigned employee (2, baseline) ----------
    v_merchant_id := new_merchant(v_branch_kemenag, v_cat_fnb, 'MRC-092', 'Warung Dengan Petugas',
        v_today - 300, 'Jl. Kemenag 90', '081211110092', 'DORMANT',
        SYSTIMESTAMP - INTERVAL '110' DAY, v_emp_officer3);
    new_tx(v_merchant_id, 'TX-092-1', 50000, SYSTIMESTAMP - INTERVAL '110' DAY, 'SUCCESS', 'QRIS');
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '1' DAY, SYSTIMESTAMP - INTERVAL '110' DAY,
           110, 'INACTIVE', 'DORMANT', 'SCHEDULER', v_job_id);

    v_merchant_id := new_merchant(v_branch_menteng, v_cat_laundry, 'MRC-093', 'Laundry Dengan Petugas',
        v_today - 300, 'Jl. Menteng 90', '081211110093', 'DORMANT',
        SYSTIMESTAMP - INTERVAL '115' DAY, v_emp_officer4);
    new_tx(v_merchant_id, 'TX-093-1', 22000, SYSTIMESTAMP - INTERVAL '115' DAY, 'SUCCESS', 'QRIS');
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '1' DAY, SYSTIMESTAMP - INTERVAL '115' DAY,
           115, 'INACTIVE', 'DORMANT', 'SCHEDULER', v_job_id);

    -- ---------- C17: Banyak transaksi campuran (2) ----------
    v_merchant_id := new_merchant(v_branch_pecenongan, v_cat_fnb, 'MRC-100', 'Resto Banyak Transaksi',
        v_today - 200, 'Jl. Pecenongan 100', '081211110100', 'ACTIVE',
        SYSTIMESTAMP - INTERVAL '2' DAY, v_emp_officer1);
    new_tx(v_merchant_id, 'TX-100-01', 10000, SYSTIMESTAMP - INTERVAL '60' DAY, 'SUCCESS', 'QRIS');
    new_tx(v_merchant_id, 'TX-100-02', 20000, SYSTIMESTAMP - INTERVAL '50' DAY, 'SUCCESS', 'QRIS');
    new_tx(v_merchant_id, 'TX-100-03', 30000, SYSTIMESTAMP - INTERVAL '40' DAY, 'FAILED', 'QRIS');
    new_tx(v_merchant_id, 'TX-100-04', 40000, SYSTIMESTAMP - INTERVAL '30' DAY, 'SUCCESS', 'QRIS');
    new_tx(v_merchant_id, 'TX-100-05', 50000, SYSTIMESTAMP - INTERVAL '20' DAY, 'FAILED', 'QRIS');
    new_tx(v_merchant_id, 'TX-100-06', 60000, SYSTIMESTAMP - INTERVAL '15' DAY, 'SUCCESS', 'QRIS');
    new_tx(v_merchant_id, 'TX-100-07', 70000, SYSTIMESTAMP - INTERVAL '10' DAY, 'SUCCESS', 'QRIS');
    new_tx(v_merchant_id, 'TX-100-08', 80000, SYSTIMESTAMP - INTERVAL '5' DAY, 'FAILED', 'QRIS');
    new_tx(v_merchant_id, 'TX-100-09', 90000, SYSTIMESTAMP - INTERVAL '3' DAY, 'SUCCESS', 'QRIS');
    new_tx(v_merchant_id, 'TX-100-10', 100000, SYSTIMESTAMP - INTERVAL '2' DAY, 'SUCCESS', 'QRIS');

    v_merchant_id := new_merchant(v_branch_bogor, v_cat_retail, 'MRC-101', 'Toko Banyak Transaksi',
        v_today - 200, 'Jl. Pajajaran 120', '081211110101', 'ACTIVE',
        SYSTIMESTAMP - INTERVAL '1' DAY, v_emp_officer2);
    new_tx(v_merchant_id, 'TX-101-01', 15000, SYSTIMESTAMP - INTERVAL '45' DAY, 'SUCCESS', 'QRIS');
    new_tx(v_merchant_id, 'TX-101-02', 25000, SYSTIMESTAMP - INTERVAL '35' DAY, 'FAILED', 'QRIS');
    new_tx(v_merchant_id, 'TX-101-03', 35000, SYSTIMESTAMP - INTERVAL '25' DAY, 'SUCCESS', 'QRIS');
    new_tx(v_merchant_id, 'TX-101-04', 45000, SYSTIMESTAMP - INTERVAL '15' DAY, 'SUCCESS', 'QRIS');
    new_tx(v_merchant_id, 'TX-101-05', 55000, SYSTIMESTAMP - INTERVAL '1' DAY, 'SUCCESS', 'QRIS');

    -- ---------- C18: Transaksi di masa depan (1) ----------
    v_merchant_id := new_merchant(v_branch_kemenag, v_cat_fnb, 'MRC-110', 'Warung Transaksi Masa Depan',
        v_today - 100, 'Jl. Kemenag 100', '081211110110', 'ACTIVE',
        SYSTIMESTAMP + INTERVAL '5' DAY, v_emp_officer3);
    new_tx(v_merchant_id, 'TX-110-1', 50000, SYSTIMESTAMP + INTERVAL '5' DAY, 'SUCCESS', 'QRIS');

    -- ---------- C19: Merchant baru, belum transaksi (2) ----------
    v_merchant_id := new_merchant(v_branch_menteng, v_cat_jasa, 'MRC-111', 'Salon Baru Daftar',
        v_today - 10, 'Jl. Menteng 100', '081211110111', 'NEVER_ACTIVE', NULL, v_emp_officer4);
    -- tidak ada transaksi

    v_merchant_id := new_merchant(v_branch_pecenongan, v_cat_retail, 'MRC-112', 'Toko Baru Daftar',
        v_today - 20, 'Jl. Pecenongan 110', '081211110112', 'NEVER_ACTIVE', NULL, v_emp_officer1);
    -- tidak ada transaksi

    -- ---------- C20: Follow-up aktif ganda (edge case, 1) ----------
    -- Ini data "lama" yang seharusnya dicegah, tapi dibuat untuk uji validasi
    v_merchant_id := new_merchant(v_branch_bogor, v_cat_fnb, 'MRC-120', 'Resto Followup Ganda',
        v_today - 300, 'Jl. Pajajaran 130', '081211110120', 'DORMANT',
        SYSTIMESTAMP - INTERVAL '120' DAY, v_emp_officer2);
    new_tx(v_merchant_id, 'TX-120-1', 60000, SYSTIMESTAMP - INTERVAL '120' DAY, 'SUCCESS', 'QRIS');
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '1' DAY, SYSTIMESTAMP - INTERVAL '120' DAY,
           120, 'INACTIVE', 'DORMANT', 'SCHEDULER', v_job_id);
    new_reac(v_merchant_id, v_emp_officer2, 'Lebih sering terima tunai', 'Telepon',
             v_today + 2, 'PENDING', NULL, NULL, SYSTIMESTAMP - INTERVAL '3' DAY);
    new_reac(v_merchant_id, v_emp_officer2, 'Lebih sering terima tunai', 'WA',
             v_today + 3, 'PENDING', NULL, NULL, SYSTIMESTAMP - INTERVAL '2' DAY);

COMMIT;

DBMS_OUTPUT.PUT_LINE('Seed Tahap 1 selesai: 42 merchant kasus khusus + master data.');
END;
/