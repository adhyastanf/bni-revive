-- ============================================================
-- BNI REVIVE — SEED DATA TAHAP 1 (kasus khusus)
-- Jalankan setelah DDL final.
-- Akun seed (EMPLOYEE & MERCHANT) memakai password demo: password123
-- Username merchant = kode merchant huruf kecil (contoh: mrc-000001)
-- ============================================================

DECLARE
-- ID master
v_branch_pecenongan   branch.branch_id%TYPE;
    v_branch_bogor        branch.branch_id%TYPE;
    v_branch_kemenag      branch.branch_id%TYPE;
    v_branch_jakarta_kota branch.branch_id%TYPE;
    v_branch_menteng      branch.branch_id%TYPE;

    v_role_admin    role.role_id%TYPE;
    v_role_officer  role.role_id%TYPE;
    v_role_sup      role.role_id%TYPE;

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

    -- Hash BCrypt demo untuk password "password123" (dipakai ulang untuk semua akun seed)
    c_demo_password_hash CONSTANT VARCHAR2(100)
        := '$2a$10$rhi2tzh55FtWeAjbIeo9YOVJWbUCroGB7N.xbagFGb.2Gt.EYSJ8C';

    -- Helper: buat merchant, return ID
    FUNCTION new_merchant(
        p_branch   NUMBER, p_category NUMBER, p_code VARCHAR2, p_name VARCHAR2,
        p_reg      TIMESTAMP, p_addr VARCHAR2, p_phone VARCHAR2,
        p_status   VARCHAR2, p_last_succ TIMESTAMP,
        p_assigned NUMBER
    ) RETURN NUMBER IS
        v_id merchant.merchant_id%TYPE;
BEGIN
INSERT INTO merchant (branch_id, category_id, merchant_code, merchant_name,
                      registered_at, address, phone, merchant_status,
                      created_at, updated_at,
                      last_success_transaction_at, assigned_employee_id,
                      username, password_hash, is_active)
VALUES (p_branch, p_category, p_code, p_name,
        p_reg, p_addr, p_phone, p_status,
        SYSTIMESTAMP, SYSTIMESTAMP,
        p_last_succ, p_assigned,
        LOWER(p_code), c_demo_password_hash, 'Y')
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
        p_followup TIMESTAMP, p_status VARCHAR2, p_completed TIMESTAMP, p_notes VARCHAR2,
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
-- 1. ROLE
-- =========================================================
INSERT INTO role (role_name, created_at, updated_at)
VALUES ('ADMIN', SYSTIMESTAMP, SYSTIMESTAMP)
    RETURNING role_id INTO v_role_admin;

INSERT INTO role (role_name, created_at, updated_at)
VALUES ('OFFICER', SYSTIMESTAMP, SYSTIMESTAMP)
    RETURNING role_id INTO v_role_officer;

INSERT INTO role (role_name, created_at, updated_at)
VALUES ('SUPERVISOR', SYSTIMESTAMP, SYSTIMESTAMP)
    RETURNING role_id INTO v_role_sup;

-- =========================================================
-- 2. MERCHANT_CATEGORY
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
-- 3. EMPLOYEE
-- =========================================================
INSERT INTO employee (branch_id, employee_code, employee_name, email, phone, role_id, username, password_hash, is_active, created_at, updated_at)
VALUES (NULL, 'ADM-001', 'Admin Pusat', 'admin@bni.co.id', '0811000001', v_role_admin, 'admin1', c_demo_password_hash, 'Y', SYSTIMESTAMP, SYSTIMESTAMP)
    RETURNING employee_id INTO v_emp_admin1;
INSERT INTO employee (branch_id, employee_code, employee_name, email, phone, role_id, username, password_hash, is_active, created_at, updated_at)
VALUES (NULL, 'ADM-002', 'Admin Bogor', 'admin.bogor@bni.co.id', '0811000002', v_role_admin, 'admin2', c_demo_password_hash, 'Y', SYSTIMESTAMP, SYSTIMESTAMP)
    RETURNING employee_id INTO v_emp_admin2;
INSERT INTO employee (branch_id, employee_code, employee_name, email, phone, role_id, username, password_hash, is_active, created_at, updated_at)
VALUES (NULL, 'ADM-003', 'Admin Menteng', 'admin.menteng@bni.co.id', '0811000003', v_role_admin, 'admin3', c_demo_password_hash, 'Y', SYSTIMESTAMP, SYSTIMESTAMP)
    RETURNING employee_id INTO v_emp_admin3;

INSERT INTO employee (branch_id, employee_code, employee_name, email, phone, role_id, username, password_hash, is_active, created_at, updated_at)
VALUES (v_branch_pecenongan, 'OFF-001', 'Budi Santoso', 'budi@bni.co.id', '0812000001', v_role_officer, 'officer1', c_demo_password_hash, 'Y', SYSTIMESTAMP, SYSTIMESTAMP)
    RETURNING employee_id INTO v_emp_officer1;
INSERT INTO employee (branch_id, employee_code, employee_name, email, phone, role_id, username, password_hash, is_active, created_at, updated_at)
VALUES (v_branch_bogor, 'OFF-002', 'Siti Rahayu', 'siti@bni.co.id', '0812000002', v_role_officer, 'officer2', c_demo_password_hash, 'Y', SYSTIMESTAMP, SYSTIMESTAMP)
    RETURNING employee_id INTO v_emp_officer2;
INSERT INTO employee (branch_id, employee_code, employee_name, email, phone, role_id, username, password_hash, is_active, created_at, updated_at)
VALUES (v_branch_kemenag, 'OFF-003', 'Agus Wijaya', 'agus@bni.co.id', '0812000003', v_role_officer, 'officer3', c_demo_password_hash, 'Y', SYSTIMESTAMP, SYSTIMESTAMP)
    RETURNING employee_id INTO v_emp_officer3;
INSERT INTO employee (branch_id, employee_code, employee_name, email, phone, role_id, username, password_hash, is_active, created_at, updated_at)
VALUES (v_branch_menteng, 'OFF-004', 'Dewi Lestari', 'dewi@bni.co.id', '0812000004', v_role_officer, 'officer4', c_demo_password_hash, 'Y', SYSTIMESTAMP, SYSTIMESTAMP)
    RETURNING employee_id INTO v_emp_officer4;

INSERT INTO employee (branch_id, employee_code, employee_name, email, phone, role_id, username, password_hash, is_active, created_at, updated_at)
VALUES (v_branch_pecenongan, 'SUP-001', 'Hendra Gunawan', 'hendra@bni.co.id', '0813000001', v_role_sup, 'sup1', c_demo_password_hash, 'Y', SYSTIMESTAMP, SYSTIMESTAMP)
    RETURNING employee_id INTO v_emp_sup1;
INSERT INTO employee (branch_id, employee_code, employee_name, email, phone, role_id, username, password_hash, is_active, created_at, updated_at)
VALUES (v_branch_bogor, 'SUP-002', 'Rina Marlina', 'rina@bni.co.id', '0813000002', v_role_sup, 'sup2', c_demo_password_hash, 'Y', SYSTIMESTAMP, SYSTIMESTAMP)
    RETURNING employee_id INTO v_emp_sup2;
INSERT INTO employee (branch_id, employee_code, employee_name, email, phone, role_id, username, password_hash, is_active, created_at, updated_at)
VALUES (v_branch_menteng, 'SUP-003', 'Fajar Nugroho', 'fajar@bni.co.id', '0813000003', v_role_sup, 'sup3', c_demo_password_hash, 'Y', SYSTIMESTAMP, SYSTIMESTAMP)
    RETURNING employee_id INTO v_emp_sup3;

-- =========================================================
-- 4. JOB_LOCK & JOB_LOG (lock + riwayat job untuk traceability)
-- =========================================================
INSERT INTO job_lock (job_name, locked_at)
VALUES ('DAILY_DORMANCY_CHECK', NULL);

INSERT INTO job_log (job_name, started_at, finished_at, execution_status,
                     processed_count, error_count, error_message,
                     created_at, duration_ms, triggered_by)
VALUES ('DAILY_DORMANCY_CHECK', SYSTIMESTAMP - 30, SYSTIMESTAMP - 30 + INTERVAL '4' SECOND,
        'SUCCESS', 1250, 0, NULL, SYSTIMESTAMP, 4000, 'SCHEDULER')
    RETURNING job_log_id INTO v_job_id;

INSERT INTO job_log (job_name, started_at, finished_at, execution_status,
                     processed_count, error_count, error_message,
                     created_at, duration_ms, triggered_by)
VALUES ('DAILY_DORMANCY_CHECK', SYSTIMESTAMP - 1, SYSTIMESTAMP - 1 + INTERVAL '5' SECOND,
        'SUCCESS', 1250, 0, NULL, SYSTIMESTAMP, 5000, 'SCHEDULER');

-- =========================================================
-- 5. MERCHANT KASUS KHUSUS
-- =========================================================

-- ---------- C1: ACTIVE (4 merchant) ----------
v_merchant_id := new_merchant(v_branch_pecenongan, v_cat_fnb, 'MRC-000001', 'Warung Kopi Nusantara',
        SYSTIMESTAMP - INTERVAL '200' DAY, 'Jl. Pecenongan 10', '081211110001', 'ACTIVE',
        SYSTIMESTAMP - INTERVAL '5' DAY, v_emp_officer1);
    new_tx(v_merchant_id, 'TX-001-1', 50000, SYSTIMESTAMP - INTERVAL '5' DAY, 'SUCCESS', 'QRIS');
    new_tx(v_merchant_id, 'TX-001-2', 75000, SYSTIMESTAMP - INTERVAL '3' DAY, 'SUCCESS', 'QRIS');
    new_tx(v_merchant_id, 'TX-001-3', 30000, SYSTIMESTAMP - INTERVAL '1' DAY, 'SUCCESS', 'QRIS');

    v_merchant_id := new_merchant(v_branch_bogor, v_cat_retail, 'MRC-000002', 'Toko Makmur',
        SYSTIMESTAMP - INTERVAL '150' DAY, 'Jl. Pajajaran 20', '081211110002', 'ACTIVE',
        SYSTIMESTAMP - INTERVAL '10' DAY, v_emp_officer2);
    new_tx(v_merchant_id, 'TX-002-1', 120000, SYSTIMESTAMP - INTERVAL '10' DAY, 'SUCCESS', 'QRIS');

    v_merchant_id := new_merchant(v_branch_kemenag, v_cat_jasa, 'MRC-000003', 'Salon Cantik',
        SYSTIMESTAMP - INTERVAL '100' DAY, 'Jl. Kemenag 5', '081211110003', 'ACTIVE',
        SYSTIMESTAMP - INTERVAL '2' DAY, v_emp_officer3);
    new_tx(v_merchant_id, 'TX-003-1', 200000, SYSTIMESTAMP - INTERVAL '2' DAY, 'SUCCESS', 'QRIS');

    v_merchant_id := new_merchant(v_branch_menteng, v_cat_laundry, 'MRC-000004', 'Laundry Bersih',
        SYSTIMESTAMP - INTERVAL '80' DAY, 'Jl. Menteng 8', '081211110004', 'ACTIVE',
        SYSTIMESTAMP - INTERVAL '1' DAY, v_emp_officer4);
    new_tx(v_merchant_id, 'TX-004-1', 40000, SYSTIMESTAMP - INTERVAL '1' DAY, 'SUCCESS', 'QRIS');

    -- ---------- C2: AT_RISK (3 merchant, boundary 30 & 59) ----------
    v_merchant_id := new_merchant(v_branch_pecenongan, v_cat_fnb, 'MRC-000010', 'Kafe Sudut',
        SYSTIMESTAMP - INTERVAL '200' DAY, 'Jl. Pecenongan 11', '081211110010', 'AT_RISK',
        SYSTIMESTAMP - INTERVAL '30' DAY, v_emp_officer1);
    new_tx(v_merchant_id, 'TX-010-1', 60000, SYSTIMESTAMP - INTERVAL '30' DAY, 'SUCCESS', 'QRIS');

    v_merchant_id := new_merchant(v_branch_bogor, v_cat_retail, 'MRC-000011', 'Toko Sembako Jaya',
        SYSTIMESTAMP - INTERVAL '180' DAY, 'Jl. Pajajaran 30', '081211110011', 'AT_RISK',
        SYSTIMESTAMP - INTERVAL '45' DAY, v_emp_officer2);
    new_tx(v_merchant_id, 'TX-011-1', 90000, SYSTIMESTAMP - INTERVAL '45' DAY, 'SUCCESS', 'QRIS');

    v_merchant_id := new_merchant(v_branch_kemenag, v_cat_fnb, 'MRC-000012', 'Warung Makan Bu Tini',
        SYSTIMESTAMP - INTERVAL '170' DAY, 'Jl. Kemenag 12', '081211110012', 'AT_RISK',
        SYSTIMESTAMP - INTERVAL '59' DAY, v_emp_officer3);
    new_tx(v_merchant_id, 'TX-012-1', 45000, SYSTIMESTAMP - INTERVAL '59' DAY, 'SUCCESS', 'QRIS');

    -- ---------- C3: INACTIVE (3 merchant, boundary 60 & 89) ----------
    v_merchant_id := new_merchant(v_branch_menteng, v_cat_jasa, 'MRC-000020', 'Bengkel Motor Sejahtera',
        SYSTIMESTAMP - INTERVAL '250' DAY, 'Jl. Menteng 20', '081211110020', 'INACTIVE',
        SYSTIMESTAMP - INTERVAL '60' DAY, v_emp_officer4);
    new_tx(v_merchant_id, 'TX-020-1', 150000, SYSTIMESTAMP - INTERVAL '60' DAY, 'SUCCESS', 'QRIS');

    v_merchant_id := new_merchant(v_branch_pecenongan, v_cat_retail, 'MRC-000021', 'Toko Kelontong Pak Budi',
        SYSTIMESTAMP - INTERVAL '300' DAY, 'Jl. Pecenongan 21', '081211110021', 'INACTIVE',
        SYSTIMESTAMP - INTERVAL '75' DAY, v_emp_officer1);
    new_tx(v_merchant_id, 'TX-021-1', 30000, SYSTIMESTAMP - INTERVAL '75' DAY, 'SUCCESS', 'QRIS');

    v_merchant_id := new_merchant(v_branch_bogor, v_cat_laundry, 'MRC-000022', 'Laundry Kilat',
        SYSTIMESTAMP - INTERVAL '280' DAY, 'Jl. Pajajaran 40', '081211110022', 'INACTIVE',
        SYSTIMESTAMP - INTERVAL '89' DAY, v_emp_officer2);
    new_tx(v_merchant_id, 'TX-022-1', 25000, SYSTIMESTAMP - INTERVAL '89' DAY, 'SUCCESS', 'QRIS');

    -- ---------- C4: DORMANT baseline (4 merchant, boundary 90) ----------
    v_merchant_id := new_merchant(v_branch_pecenongan, v_cat_fnb, 'MRC-000030', 'Kopi Nusantara',
        SYSTIMESTAMP - INTERVAL '400' DAY, 'Jl. Pecenongan 30', '081211110030', 'DORMANT',
        SYSTIMESTAMP - INTERVAL '90' DAY, v_emp_officer1);
    new_tx(v_merchant_id, 'TX-030-1', 50000, SYSTIMESTAMP - INTERVAL '90' DAY, 'SUCCESS', 'QRIS');
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '1' DAY, SYSTIMESTAMP - INTERVAL '90' DAY,
           90, 'INACTIVE', 'DORMANT', 'SCHEDULER', v_job_id);

    v_merchant_id := new_merchant(v_branch_bogor, v_cat_retail, 'MRC-000031', 'Toko Makmur Jaya',
        SYSTIMESTAMP - INTERVAL '400' DAY, 'Jl. Pajajaran 50', '081211110031', 'DORMANT',
        SYSTIMESTAMP - INTERVAL '112' DAY, v_emp_officer2);
    new_tx(v_merchant_id, 'TX-031-1', 80000, SYSTIMESTAMP - INTERVAL '112' DAY, 'SUCCESS', 'QRIS');
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '1' DAY, SYSTIMESTAMP - INTERVAL '112' DAY,
           112, 'INACTIVE', 'DORMANT', 'SCHEDULER', v_job_id);

    v_merchant_id := new_merchant(v_branch_kemenag, v_cat_fnb, 'MRC-000032', 'Warung Berkah',
        SYSTIMESTAMP - INTERVAL '400' DAY, 'Jl. Kemenag 30', '081211110032', 'DORMANT',
        SYSTIMESTAMP - INTERVAL '98' DAY, v_emp_officer3);
    new_tx(v_merchant_id, 'TX-032-1', 35000, SYSTIMESTAMP - INTERVAL '98' DAY, 'SUCCESS', 'QRIS');
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '1' DAY, SYSTIMESTAMP - INTERVAL '98' DAY,
           98, 'INACTIVE', 'DORMANT', 'SCHEDULER', v_job_id);

    v_merchant_id := new_merchant(v_branch_menteng, v_cat_laundry, 'MRC-000033', 'Laundry Jaya',
        SYSTIMESTAMP - INTERVAL '400' DAY, 'Jl. Menteng 30', '081211110033', 'DORMANT',
        SYSTIMESTAMP - INTERVAL '125' DAY, v_emp_officer4);
    new_tx(v_merchant_id, 'TX-033-1', 22000, SYSTIMESTAMP - INTERVAL '125' DAY, 'SUCCESS', 'QRIS');
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '1' DAY, SYSTIMESTAMP - INTERVAL '125' DAY,
           125, 'INACTIVE', 'DORMANT', 'SCHEDULER', v_job_id);

    -- ---------- C5: NEVER_ACTIVE (3 merchant) ----------
    v_merchant_id := new_merchant(v_branch_pecenongan, v_cat_retail, 'MRC-000040', 'Toko Baru Buka',
        SYSTIMESTAMP - INTERVAL '60' DAY, 'Jl. Pecenongan 40', '081211110040', 'NEVER_ACTIVE', NULL, v_emp_officer1);

    v_merchant_id := new_merchant(v_branch_bogor, v_cat_fnb, 'MRC-000041', 'Depot Air Minum',
        SYSTIMESTAMP - INTERVAL '45' DAY, 'Jl. Pajajaran 60', '081211110041', 'NEVER_ACTIVE', NULL, v_emp_officer2);

    v_merchant_id := new_merchant(v_branch_menteng, v_cat_jasa, 'MRC-000042', 'Servis AC Baru',
        SYSTIMESTAMP - INTERVAL '30' DAY, 'Jl. Menteng 40', '081211110042', 'NEVER_ACTIVE', NULL, v_emp_officer4);

    -- ---------- C6: NEVER_ACTIVE tapi punya FAILED/PENDING (2 merchant) ----------
    v_merchant_id := new_merchant(v_branch_kemenag, v_cat_fnb, 'MRC-000050', 'Warung Gagal Transaksi',
        SYSTIMESTAMP - INTERVAL '70' DAY, 'Jl. Kemenag 40', '081211110050', 'NEVER_ACTIVE', NULL, v_emp_officer3);
    new_tx(v_merchant_id, 'TX-050-1', 40000, SYSTIMESTAMP - INTERVAL '10' DAY, 'FAILED', 'QRIS');
    new_tx(v_merchant_id, 'TX-050-2', 55000, SYSTIMESTAMP - INTERVAL '5' DAY, 'PENDING', 'QRIS');

    v_merchant_id := new_merchant(v_branch_pecenongan, v_cat_retail, 'MRC-000051', 'Toko Belum Sukses',
        SYSTIMESTAMP - INTERVAL '80' DAY, 'Jl. Pecenongan 50', '081211110051', 'NEVER_ACTIVE', NULL, v_emp_officer1);
    new_tx(v_merchant_id, 'TX-051-1', 10000, SYSTIMESTAMP - INTERVAL '20' DAY, 'FAILED', 'QRIS');

    -- ---------- C7: DORMANT + follow-up PENDING (2) ----------
    v_merchant_id := new_merchant(v_branch_bogor, v_cat_retail, 'MRC-000060', 'Toko Pending Followup',
        SYSTIMESTAMP - INTERVAL '300' DAY, 'Jl. Pajajaran 70', '081211110060', 'DORMANT',
        SYSTIMESTAMP - INTERVAL '100' DAY, v_emp_officer2);
    new_tx(v_merchant_id, 'TX-060-1', 50000, SYSTIMESTAMP - INTERVAL '100' DAY, 'SUCCESS', 'QRIS');
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '1' DAY, SYSTIMESTAMP - INTERVAL '100' DAY,
           100, 'INACTIVE', 'DORMANT', 'SCHEDULER', v_job_id);
    new_reac(v_merchant_id, v_emp_officer2, 'TUNAI', 'Telepon & edukasi QRIS',
             SYSTIMESTAMP + INTERVAL '3' DAY, 'PENDING', NULL, NULL, SYSTIMESTAMP - INTERVAL '2' DAY);

    v_merchant_id := new_merchant(v_branch_kemenag, v_cat_fnb, 'MRC-000061', 'Warung Pending Followup',
        SYSTIMESTAMP - INTERVAL '300' DAY, 'Jl. Kemenag 50', '081211110061', 'DORMANT',
        SYSTIMESTAMP - INTERVAL '95' DAY, v_emp_officer3);
    new_tx(v_merchant_id, 'TX-061-1', 45000, SYSTIMESTAMP - INTERVAL '95' DAY, 'SUCCESS', 'QRIS');
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '1' DAY, SYSTIMESTAMP - INTERVAL '95' DAY,
           95, 'INACTIVE', 'DORMANT', 'SCHEDULER', v_job_id);
    new_reac(v_merchant_id, v_emp_officer3, 'BELUM_PAHAM', 'Kirim brosur',
             SYSTIMESTAMP + INTERVAL '5' DAY, 'PENDING', NULL, NULL, SYSTIMESTAMP - INTERVAL '1' DAY);

    -- ---------- C8: DORMANT + CONTACTED (2) ----------
    v_merchant_id := new_merchant(v_branch_menteng, v_cat_jasa, 'MRC-000062', 'Salon Contacted',
        SYSTIMESTAMP - INTERVAL '300' DAY, 'Jl. Menteng 50', '081211110062', 'DORMANT',
        SYSTIMESTAMP - INTERVAL '105' DAY, v_emp_officer4);
    new_tx(v_merchant_id, 'TX-062-1', 70000, SYSTIMESTAMP - INTERVAL '105' DAY, 'SUCCESS', 'QRIS');
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '1' DAY, SYSTIMESTAMP - INTERVAL '105' DAY,
           105, 'INACTIVE', 'DORMANT', 'SCHEDULER', v_job_id);
    new_reac(v_merchant_id, v_emp_officer4, 'QRIS_BANK_LAIN', 'Hubungi via WA',
             SYSTIMESTAMP + INTERVAL '2' DAY, 'CONTACTED', NULL, 'Sudah WA, belum respon', SYSTIMESTAMP - INTERVAL '3' DAY);

    v_merchant_id := new_merchant(v_branch_pecenongan, v_cat_laundry, 'MRC-000063', 'Laundry Contacted',
        SYSTIMESTAMP - INTERVAL '300' DAY, 'Jl. Pecenongan 60', '081211110063', 'DORMANT',
        SYSTIMESTAMP - INTERVAL '115' DAY, v_emp_officer1);
    new_tx(v_merchant_id, 'TX-063-1', 30000, SYSTIMESTAMP - INTERVAL '115' DAY, 'SUCCESS', 'QRIS');
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '1' DAY, SYSTIMESTAMP - INTERVAL '115' DAY,
           115, 'INACTIVE', 'DORMANT', 'SCHEDULER', v_job_id);
    new_reac(v_merchant_id, v_emp_officer1, 'KENDALA_TEKNIS', 'Bantu setting ulang',
             SYSTIMESTAMP + INTERVAL '1' DAY, 'CONTACTED', NULL, NULL, SYSTIMESTAMP - INTERVAL '4' DAY);

    -- ---------- C9: DORMANT + SCHEDULED (2) ----------
    v_merchant_id := new_merchant(v_branch_bogor, v_cat_fnb, 'MRC-000064', 'Resto Scheduled',
        SYSTIMESTAMP - INTERVAL '300' DAY, 'Jl. Pajajaran 80', '081211110064', 'DORMANT',
        SYSTIMESTAMP - INTERVAL '120' DAY, v_emp_officer2);
    new_tx(v_merchant_id, 'TX-064-1', 90000, SYSTIMESTAMP - INTERVAL '120' DAY, 'SUCCESS', 'QRIS');
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '1' DAY, SYSTIMESTAMP - INTERVAL '120' DAY,
           120, 'INACTIVE', 'DORMANT', 'SCHEDULER', v_job_id);
    new_reac(v_merchant_id, v_emp_officer2, 'USAHA_TUTUP', 'Jadwalkan kunjungan',
             SYSTIMESTAMP + INTERVAL '7' DAY, 'SCHEDULED', NULL, 'Kunjungan minggu depan', SYSTIMESTAMP - INTERVAL '5' DAY);

    v_merchant_id := new_merchant(v_branch_kemenag, v_cat_retail, 'MRC-000065', 'Toko Scheduled',
        SYSTIMESTAMP - INTERVAL '300' DAY, 'Jl. Kemenag 60', '081211110065', 'DORMANT',
        SYSTIMESTAMP - INTERVAL '110' DAY, v_emp_officer3);
    new_tx(v_merchant_id, 'TX-065-1', 55000, SYSTIMESTAMP - INTERVAL '110' DAY, 'SUCCESS', 'QRIS');
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '1' DAY, SYSTIMESTAMP - INTERVAL '110' DAY,
           110, 'INACTIVE', 'DORMANT', 'SCHEDULER', v_job_id);
    new_reac(v_merchant_id, v_emp_officer3, 'KENDALA_SETTLEMENT', 'Jadwalkan training',
             SYSTIMESTAMP + INTERVAL '4' DAY, 'SCHEDULED', NULL, NULL, SYSTIMESTAMP - INTERVAL '3' DAY);

    -- ---------- C10: DORMANT + COMPLETED (2) ----------
    v_merchant_id := new_merchant(v_branch_menteng, v_cat_laundry, 'MRC-000066', 'Laundry Completed',
        SYSTIMESTAMP - INTERVAL '300' DAY, 'Jl. Menteng 60', '081211110066', 'DORMANT',
        SYSTIMESTAMP - INTERVAL '130' DAY, v_emp_officer4);
    new_tx(v_merchant_id, 'TX-066-1', 25000, SYSTIMESTAMP - INTERVAL '130' DAY, 'SUCCESS', 'QRIS');
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '1' DAY, SYSTIMESTAMP - INTERVAL '130' DAY,
           130, 'INACTIVE', 'DORMANT', 'SCHEDULER', v_job_id);
    new_reac(v_merchant_id, v_emp_officer4, 'TUNAI', 'Edukasi & bantu pasang QRIS baru',
             SYSTIMESTAMP - INTERVAL '10' DAY, 'COMPLETED', SYSTIMESTAMP - INTERVAL '5' DAY, 'Berhasil reaktivasi', SYSTIMESTAMP - INTERVAL '20' DAY);

    v_merchant_id := new_merchant(v_branch_pecenongan, v_cat_fnb, 'MRC-000067', 'Warung Completed',
        SYSTIMESTAMP - INTERVAL '300' DAY, 'Jl. Pecenongan 70', '081211110067', 'DORMANT',
        SYSTIMESTAMP - INTERVAL '140' DAY, v_emp_officer1);
    new_tx(v_merchant_id, 'TX-067-1', 40000, SYSTIMESTAMP - INTERVAL '140' DAY, 'SUCCESS', 'QRIS');
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '1' DAY, SYSTIMESTAMP - INTERVAL '140' DAY,
           140, 'INACTIVE', 'DORMANT', 'SCHEDULER', v_job_id);
    new_reac(v_merchant_id, v_emp_officer1, 'BELUM_PAHAM', 'Training ulang',
             SYSTIMESTAMP - INTERVAL '8' DAY, 'COMPLETED', SYSTIMESTAMP - INTERVAL '3' DAY, 'Sudah transaksi lagi', SYSTIMESTAMP - INTERVAL '15' DAY);

    -- ---------- C11: DORMANT + FAILED (2) ----------
    v_merchant_id := new_merchant(v_branch_bogor, v_cat_retail, 'MRC-000068', 'Toko Failed',
        SYSTIMESTAMP - INTERVAL '300' DAY, 'Jl. Pajajaran 90', '081211110068', 'DORMANT',
        SYSTIMESTAMP - INTERVAL '150' DAY, v_emp_officer2);
    new_tx(v_merchant_id, 'TX-068-1', 60000, SYSTIMESTAMP - INTERVAL '150' DAY, 'SUCCESS', 'QRIS');
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '1' DAY, SYSTIMESTAMP - INTERVAL '150' DAY,
           150, 'INACTIVE', 'DORMANT', 'SCHEDULER', v_job_id);
    new_reac(v_merchant_id, v_emp_officer2, 'USAHA_TUTUP', 'Kunjungan langsung',
             SYSTIMESTAMP - INTERVAL '20' DAY, 'FAILED', NULL, 'Usaha sudah tutup permanen', SYSTIMESTAMP - INTERVAL '30' DAY);

    v_merchant_id := new_merchant(v_branch_kemenag, v_cat_jasa, 'MRC-000069', 'Servis Failed',
        SYSTIMESTAMP - INTERVAL '300' DAY, 'Jl. Kemenag 70', '081211110069', 'DORMANT',
        SYSTIMESTAMP - INTERVAL '160' DAY, v_emp_officer3);
    new_tx(v_merchant_id, 'TX-069-1', 85000, SYSTIMESTAMP - INTERVAL '160' DAY, 'SUCCESS', 'QRIS');
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '1' DAY, SYSTIMESTAMP - INTERVAL '160' DAY,
           160, 'INACTIVE', 'DORMANT', 'SCHEDULER', v_job_id);
    new_reac(v_merchant_id, v_emp_officer3, 'QRIS_BANK_LAIN', 'Tawarkan insentif',
             SYSTIMESTAMP - INTERVAL '15' DAY, 'FAILED', NULL, 'Merchant tetap pakai bank lain', SYSTIMESTAMP - INTERVAL '25' DAY);

    -- ---------- C12: DORMANT + CANCELLED (2) ----------
    v_merchant_id := new_merchant(v_branch_menteng, v_cat_fnb, 'MRC-000070', 'Kafe Cancelled',
        SYSTIMESTAMP - INTERVAL '300' DAY, 'Jl. Menteng 70', '081211110070', 'DORMANT',
        SYSTIMESTAMP - INTERVAL '170' DAY, v_emp_officer4);
    new_tx(v_merchant_id, 'TX-070-1', 55000, SYSTIMESTAMP - INTERVAL '170' DAY, 'SUCCESS', 'QRIS');
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '1' DAY, SYSTIMESTAMP - INTERVAL '170' DAY,
           170, 'INACTIVE', 'DORMANT', 'SCHEDULER', v_job_id);
    new_reac(v_merchant_id, v_emp_officer4, NULL, 'Batal follow-up',
             SYSTIMESTAMP - INTERVAL '10' DAY, 'CANCELLED', NULL, 'Merchant duplikat dengan MRC-030', SYSTIMESTAMP - INTERVAL '12' DAY);

    v_merchant_id := new_merchant(v_branch_pecenongan, v_cat_retail, 'MRC-000071', 'Toko Cancelled',
        SYSTIMESTAMP - INTERVAL '300' DAY, 'Jl. Pecenongan 80', '081211110071', 'DORMANT',
        SYSTIMESTAMP - INTERVAL '180' DAY, v_emp_officer1);
    new_tx(v_merchant_id, 'TX-071-1', 30000, SYSTIMESTAMP - INTERVAL '180' DAY, 'SUCCESS', 'QRIS');
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '1' DAY, SYSTIMESTAMP - INTERVAL '180' DAY,
           180, 'INACTIVE', 'DORMANT', 'SCHEDULER', v_job_id);
    new_reac(v_merchant_id, v_emp_officer1, NULL, 'Batal follow-up',
             SYSTIMESTAMP - INTERVAL '5' DAY, 'CANCELLED', NULL, 'Merchant sudah transaksi lagi', SYSTIMESTAMP - INTERVAL '7' DAY);

    -- ---------- C13: SIKLUS GANDA — COMPLETED lama, DORMANT lagi, belum follow-up baru ----------
    v_merchant_id := new_merchant(v_branch_bogor, v_cat_laundry, 'MRC-000080', 'Laundry Siklus Ganda',
        SYSTIMESTAMP - INTERVAL '500' DAY, 'Jl. Pajajaran 100', '081211110080', 'DORMANT',
        SYSTIMESTAMP - INTERVAL '95' DAY, v_emp_officer2);
    new_tx(v_merchant_id, 'TX-080-1', 20000, SYSTIMESTAMP - INTERVAL '400' DAY, 'SUCCESS', 'QRIS');
    new_tx(v_merchant_id, 'TX-080-2', 30000, SYSTIMESTAMP - INTERVAL '95' DAY, 'SUCCESS', 'QRIS');
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '380' DAY, SYSTIMESTAMP - INTERVAL '400' DAY,
           20, 'INACTIVE', 'DORMANT', 'SCHEDULER', v_job_id);
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '370' DAY, SYSTIMESTAMP - INTERVAL '400' DAY,
           30, 'DORMANT', 'ACTIVE', 'SCHEDULER', v_job_id);
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '1' DAY, SYSTIMESTAMP - INTERVAL '95' DAY,
           95, 'ACTIVE', 'DORMANT', 'SCHEDULER', v_job_id);
    new_reac(v_merchant_id, v_emp_officer2, 'TUNAI', 'Edukasi QRIS',
             SYSTIMESTAMP - INTERVAL '375' DAY, 'COMPLETED', SYSTIMESTAMP - INTERVAL '372' DAY, 'Berhasil siklus 1', SYSTIMESTAMP - INTERVAL '375' DAY);

    -- C13 kedua
    v_merchant_id := new_merchant(v_branch_kemenag, v_cat_fnb, 'MRC-000081', 'Warung Siklus Ganda',
        SYSTIMESTAMP - INTERVAL '500' DAY, 'Jl. Kemenag 80', '081211110081', 'DORMANT',
        SYSTIMESTAMP - INTERVAL '100' DAY, v_emp_officer3);
    new_tx(v_merchant_id, 'TX-081-1', 35000, SYSTIMESTAMP - INTERVAL '450' DAY, 'SUCCESS', 'QRIS');
    new_tx(v_merchant_id, 'TX-081-2', 45000, SYSTIMESTAMP - INTERVAL '100' DAY, 'SUCCESS', 'QRIS');
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '430' DAY, SYSTIMESTAMP - INTERVAL '450' DAY,
           20, 'INACTIVE', 'DORMANT', 'SCHEDULER', v_job_id);
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '420' DAY, SYSTIMESTAMP - INTERVAL '450' DAY,
           30, 'DORMANT', 'ACTIVE', 'SCHEDULER', v_job_id);
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '1' DAY, SYSTIMESTAMP - INTERVAL '100' DAY,
           100, 'ACTIVE', 'DORMANT', 'SCHEDULER', v_job_id);
    new_reac(v_merchant_id, v_emp_officer3, 'BELUM_PAHAM', 'Training',
             SYSTIMESTAMP - INTERVAL '425' DAY, 'COMPLETED', SYSTIMESTAMP - INTERVAL '422' DAY, 'Berhasil siklus 1', SYSTIMESTAMP - INTERVAL '425' DAY);

    -- ---------- C14: SIKLUS GANDA dengan follow-up PENDING di siklus 2 (1) ----------
    v_merchant_id := new_merchant(v_branch_menteng, v_cat_jasa, 'MRC-000082', 'Salon Siklus Baru',
        SYSTIMESTAMP - INTERVAL '500' DAY, 'Jl. Menteng 80', '081211110082', 'DORMANT',
        SYSTIMESTAMP - INTERVAL '92' DAY, v_emp_officer4);
    new_tx(v_merchant_id, 'TX-082-1', 40000, SYSTIMESTAMP - INTERVAL '420' DAY, 'SUCCESS', 'QRIS');
    new_tx(v_merchant_id, 'TX-082-2', 50000, SYSTIMESTAMP - INTERVAL '92' DAY, 'SUCCESS', 'QRIS');
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '400' DAY, SYSTIMESTAMP - INTERVAL '420' DAY,
           20, 'INACTIVE', 'DORMANT', 'SCHEDULER', v_job_id);
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '390' DAY, SYSTIMESTAMP - INTERVAL '420' DAY,
           30, 'DORMANT', 'ACTIVE', 'SCHEDULER', v_job_id);
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '1' DAY, SYSTIMESTAMP - INTERVAL '92' DAY,
           92, 'ACTIVE', 'DORMANT', 'SCHEDULER', v_job_id);
    new_reac(v_merchant_id, v_emp_officer4, 'USAHA_TUTUP', 'Kunjungan',
             SYSTIMESTAMP - INTERVAL '395' DAY, 'COMPLETED', SYSTIMESTAMP - INTERVAL '392' DAY, 'Siklus 1 berhasil', SYSTIMESTAMP - INTERVAL '395' DAY);
    new_reac(v_merchant_id, v_emp_officer4, 'KENDALA_TEKNIS', 'Cek perangkat',
             SYSTIMESTAMP + INTERVAL '2' DAY, 'PENDING', NULL, NULL, SYSTIMESTAMP - INTERVAL '2' DAY);

    -- ---------- C15: DORMANT tanpa assigned employee (2) ----------
    v_merchant_id := new_merchant(v_branch_pecenongan, v_cat_fnb, 'MRC-000090', 'Warung Tanpa Petugas',
        SYSTIMESTAMP - INTERVAL '300' DAY, 'Jl. Pecenongan 90', '081211110090', 'DORMANT',
        SYSTIMESTAMP - INTERVAL '100' DAY, NULL);
    new_tx(v_merchant_id, 'TX-090-1', 30000, SYSTIMESTAMP - INTERVAL '100' DAY, 'SUCCESS', 'QRIS');
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '1' DAY, SYSTIMESTAMP - INTERVAL '100' DAY,
           100, 'INACTIVE', 'DORMANT', 'SCHEDULER', v_job_id);

    v_merchant_id := new_merchant(v_branch_bogor, v_cat_retail, 'MRC-000091', 'Toko Tanpa Petugas',
        SYSTIMESTAMP - INTERVAL '300' DAY, 'Jl. Pajajaran 110', '081211110091', 'DORMANT',
        SYSTIMESTAMP - INTERVAL '105' DAY, NULL);
    new_tx(v_merchant_id, 'TX-091-1', 40000, SYSTIMESTAMP - INTERVAL '105' DAY, 'SUCCESS', 'QRIS');
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '1' DAY, SYSTIMESTAMP - INTERVAL '105' DAY,
           105, 'INACTIVE', 'DORMANT', 'SCHEDULER', v_job_id);

    -- ---------- C16: DORMANT dengan assigned employee (2, baseline) ----------
    v_merchant_id := new_merchant(v_branch_kemenag, v_cat_fnb, 'MRC-000092', 'Warung Dengan Petugas',
        SYSTIMESTAMP - INTERVAL '300' DAY, 'Jl. Kemenag 90', '081211110092', 'DORMANT',
        SYSTIMESTAMP - INTERVAL '110' DAY, v_emp_officer3);
    new_tx(v_merchant_id, 'TX-092-1', 50000, SYSTIMESTAMP - INTERVAL '110' DAY, 'SUCCESS', 'QRIS');
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '1' DAY, SYSTIMESTAMP - INTERVAL '110' DAY,
           110, 'INACTIVE', 'DORMANT', 'SCHEDULER', v_job_id);

    v_merchant_id := new_merchant(v_branch_menteng, v_cat_laundry, 'MRC-000093', 'Laundry Dengan Petugas',
        SYSTIMESTAMP - INTERVAL '300' DAY, 'Jl. Menteng 90', '081211110093', 'DORMANT',
        SYSTIMESTAMP - INTERVAL '115' DAY, v_emp_officer4);
    new_tx(v_merchant_id, 'TX-093-1', 22000, SYSTIMESTAMP - INTERVAL '115' DAY, 'SUCCESS', 'QRIS');
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '1' DAY, SYSTIMESTAMP - INTERVAL '115' DAY,
           115, 'INACTIVE', 'DORMANT', 'SCHEDULER', v_job_id);

    -- ---------- C17: Banyak transaksi campuran (2) ----------
    v_merchant_id := new_merchant(v_branch_pecenongan, v_cat_fnb, 'MRC-000100', 'Resto Banyak Transaksi',
        SYSTIMESTAMP - INTERVAL '200' DAY, 'Jl. Pecenongan 100', '081211110100', 'ACTIVE',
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

    v_merchant_id := new_merchant(v_branch_bogor, v_cat_retail, 'MRC-000101', 'Toko Banyak Transaksi',
        SYSTIMESTAMP - INTERVAL '200' DAY, 'Jl. Pajajaran 120', '081211110101', 'ACTIVE',
        SYSTIMESTAMP - INTERVAL '1' DAY, v_emp_officer2);
    new_tx(v_merchant_id, 'TX-101-01', 15000, SYSTIMESTAMP - INTERVAL '45' DAY, 'SUCCESS', 'QRIS');
    new_tx(v_merchant_id, 'TX-101-02', 25000, SYSTIMESTAMP - INTERVAL '35' DAY, 'FAILED', 'QRIS');
    new_tx(v_merchant_id, 'TX-101-03', 35000, SYSTIMESTAMP - INTERVAL '25' DAY, 'SUCCESS', 'QRIS');
    new_tx(v_merchant_id, 'TX-101-04', 45000, SYSTIMESTAMP - INTERVAL '15' DAY, 'SUCCESS', 'QRIS');
    new_tx(v_merchant_id, 'TX-101-05', 55000, SYSTIMESTAMP - INTERVAL '1' DAY, 'SUCCESS', 'QRIS');

    -- ---------- C18: Transaksi di masa depan (1) ----------
    v_merchant_id := new_merchant(v_branch_kemenag, v_cat_fnb, 'MRC-000110', 'Warung Transaksi Masa Depan',
        SYSTIMESTAMP - INTERVAL '100' DAY, 'Jl. Kemenag 100', '081211110110', 'ACTIVE',
        SYSTIMESTAMP + INTERVAL '5' DAY, v_emp_officer3);
    new_tx(v_merchant_id, 'TX-110-1', 50000, SYSTIMESTAMP + INTERVAL '5' DAY, 'SUCCESS', 'QRIS');

    -- ---------- C19: Merchant baru, belum transaksi (2) ----------
    v_merchant_id := new_merchant(v_branch_menteng, v_cat_jasa, 'MRC-000111', 'Salon Baru Daftar',
        SYSTIMESTAMP - INTERVAL '10' DAY, 'Jl. Menteng 100', '081211110111', 'NEVER_ACTIVE', NULL, v_emp_officer4);

    v_merchant_id := new_merchant(v_branch_pecenongan, v_cat_retail, 'MRC-000112', 'Toko Baru Daftar',
        SYSTIMESTAMP - INTERVAL '20' DAY, 'Jl. Pecenongan 110', '081211110112', 'NEVER_ACTIVE', NULL, v_emp_officer1);

    -- ---------- C20: Follow-up aktif ganda (edge case, 1) ----------
    v_merchant_id := new_merchant(v_branch_bogor, v_cat_fnb, 'MRC-000120', 'Resto Followup Ganda',
        SYSTIMESTAMP - INTERVAL '300' DAY, 'Jl. Pajajaran 130', '081211110120', 'DORMANT',
        SYSTIMESTAMP - INTERVAL '120' DAY, v_emp_officer2);
    new_tx(v_merchant_id, 'TX-120-1', 60000, SYSTIMESTAMP - INTERVAL '120' DAY, 'SUCCESS', 'QRIS');
    new_dh(v_merchant_id, SYSTIMESTAMP - INTERVAL '1' DAY, SYSTIMESTAMP - INTERVAL '120' DAY,
           120, 'INACTIVE', 'DORMANT', 'SCHEDULER', v_job_id);
    new_reac(v_merchant_id, v_emp_officer2, 'TUNAI', 'Telepon',
             SYSTIMESTAMP + INTERVAL '2' DAY, 'PENDING', NULL, NULL, SYSTIMESTAMP - INTERVAL '3' DAY);
    new_reac(v_merchant_id, v_emp_officer2, 'TUNAI', 'WA',
             SYSTIMESTAMP + INTERVAL '3' DAY, 'PENDING', NULL, NULL, SYSTIMESTAMP - INTERVAL '2' DAY);

COMMIT;

DBMS_OUTPUT.PUT_LINE('Seed Tahap 1 selesai: 42 merchant kasus khusus + master data.');
END;
/

-- =========================================================
-- Selaraskan sequence MERCHANT_CODE dengan kode terakhir hasil seed.
-- Sequence dibuat tanpa START WITH (default mulai 1), sedangkan seed memakai
-- kode eksplisit s.d. MRC-000120, jadi next value harus digeser ke max + 1.
-- =========================================================
DECLARE
    l_start NUMBER;
BEGIN
    SELECT NVL(MAX(TO_NUMBER(REGEXP_SUBSTR(merchant_code, '[0-9]+$'))), 0) + 1
      INTO l_start
      FROM merchant
     WHERE REGEXP_LIKE(merchant_code, '^MRC-[0-9]+$');

    EXECUTE IMMEDIATE 'ALTER SEQUENCE SEQ_MERCHANT_CODE RESTART START WITH ' || l_start;
    DBMS_OUTPUT.PUT_LINE('SEQ_MERCHANT_CODE diselaraskan, next = MRC-' || LPAD(l_start, 6, '0'));
END;
/