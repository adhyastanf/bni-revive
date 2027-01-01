create sequence BNI_REVIVE.SEQ_MERCHANT_CODE
    increment by 1 cache 20 nocycle
/

create table BNI_REVIVE.BRANCH
(
    BRANCH_ID   NUMBER(10) generated always as identity
        constraint PK_BRANCH
            primary key,
    BRANCH_CODE VARCHAR2(10)  not null
        constraint UQ_BRANCH_CODE
            unique,
    BRANCH_NAME VARCHAR2(100) not null,
    CITY        VARCHAR2(100),
    ADDRESS     VARCHAR2(255),
    CREATED_AT  TIMESTAMP(6)  not null,
    UPDATED_AT  TIMESTAMP(6)
)
    /

create table BNI_REVIVE.MERCHANT_CATEGORY
(
    CATEGORY_ID   NUMBER(10) generated always as identity
        constraint PK_MERCHANT_CATEGORY
            primary key,
    CATEGORY_CODE VARCHAR2(20)  not null
        constraint UQ_CATEGORY_CODE
            unique,
    CATEGORY_NAME VARCHAR2(100) not null,
    DESCRIPTION   VARCHAR2(255),
    CREATED_AT    TIMESTAMP(6)  not null,
    UPDATED_AT    TIMESTAMP(6)
)
    /

create table BNI_REVIVE.ROLE
(
    ROLE_ID    NUMBER(10)   generated always as identity
        constraint PK_ROLE
            primary key,
    ROLE_NAME  VARCHAR2(30)                      not null
        constraint UQ_ROLE_NAME
            unique
        constraint CK_ROLE_NAME
            check (role_name IN ('ADMIN', 'OFFICER', 'SUPERVISOR')),
    CREATED_AT TIMESTAMP(6) default SYSTIMESTAMP not null,
    UPDATED_AT TIMESTAMP(6)
)
    /

create table BNI_REVIVE.JOB_LOCK
(
    JOB_NAME  VARCHAR2(100) not null
        constraint PK_JOB_LOCK
            primary key,
    LOCKED_AT TIMESTAMP(6)
)
    /

comment on table BNI_REVIVE.JOB_LOCK is 'Lock row untuk job (PESSIMISTIC_WRITE / SELECT FOR UPDATE)'
/

comment on column BNI_REVIVE.JOB_LOCK.JOB_NAME is 'Nama job, mis. DAILY_DORMANCY_CHECK'
/

comment on column BNI_REVIVE.JOB_LOCK.LOCKED_AT is 'Opsional: waktu terakhir job memegang lock (observability)'
/

create table BNI_REVIVE.JOB_LOG
(
    JOB_LOG_ID       NUMBER(10) generated always as identity
        constraint PK_JOB_LOG
            primary key,
    JOB_NAME         VARCHAR2(100) not null,
    STARTED_AT       TIMESTAMP(6)  not null,
    FINISHED_AT      TIMESTAMP(6),
    EXECUTION_STATUS VARCHAR2(20)  not null
        constraint CK_JOB_STATUS
            check (execution_status IN ('SUCCESS', 'FAILED', 'RUNNING')),
    PROCESSED_COUNT  NUMBER(10),
    ERROR_COUNT      NUMBER(10),
    ERROR_MESSAGE    VARCHAR2(1000),
    CREATED_AT       TIMESTAMP(6)  not null,
    DURATION_MS      NUMBER(10),
    TRIGGERED_BY     VARCHAR2(20)
        constraint CK_JOB_TRIGGER
            check (triggered_by IN ('SCHEDULER', 'MANUAL')),
    constraint CK_JOB_COUNTS
        check (processed_count >= 0 AND error_count >= 0)
)
    /

create table BNI_REVIVE.EMPLOYEE
(
    EMPLOYEE_ID   NUMBER(10) generated always as identity
        constraint PK_EMPLOYEE
            primary key,
    BRANCH_ID     NUMBER(10)
        constraint FK_EMPLOYEE_BRANCH
            references BNI_REVIVE.BRANCH,
    EMPLOYEE_CODE VARCHAR2(20)           not null
        constraint UQ_EMPLOYEE_CODE
            unique
        constraint CK_EMPLOYEE_CODE_FORMAT
            check (regexp_like(employee_code, '^(ADM|OFF|SUP|EMP)-[0-9]{3}$')),
    EMPLOYEE_NAME VARCHAR2(100)          not null,
    EMAIL         VARCHAR2(100),
    PHONE         VARCHAR2(20),
    IS_ACTIVE     CHAR       default 'Y' not null
        constraint CK_EMPLOYEE_ACTIVE
            check (is_active IN ('Y', 'N')),
    CREATED_AT    TIMESTAMP(6)           not null,
    UPDATED_AT    TIMESTAMP(6),
    USERNAME      VARCHAR2(50)           not null
        constraint UQ_EMPLOYEE_USERNAME
            unique,
    PASSWORD_HASH VARCHAR2(255)          not null,
    ROLE_ID       NUMBER(10)             not null
        constraint FK_EMPLOYEE_ROLE
            references BNI_REVIVE.ROLE
)
    /

create table BNI_REVIVE.MERCHANT
(
    MERCHANT_ID                 NUMBER(10) generated always as identity
        constraint PK_MERCHANT
            primary key,
    BRANCH_ID                   NUMBER(10)             not null
        constraint FK_MERCHANT_BRANCH
            references BNI_REVIVE.BRANCH,
    CATEGORY_ID                 NUMBER(10)             not null
        constraint FK_MERCHANT_CATEGORY
            references BNI_REVIVE.MERCHANT_CATEGORY,
    MERCHANT_CODE               VARCHAR2(30)           not null
        constraint UQ_MERCHANT_CODE
            unique,
    MERCHANT_NAME               VARCHAR2(100)          not null,
    REGISTERED_AT               TIMESTAMP(6)           not null,
    ADDRESS                     VARCHAR2(255),
    PHONE                       VARCHAR2(20),
    MERCHANT_STATUS             VARCHAR2(20)           not null
        constraint CK_MERCHANT_STATUS
            check (merchant_status IN ('ACTIVE', 'AT_RISK', 'INACTIVE', 'DORMANT', 'NEVER_ACTIVE')),
    CREATED_AT                  TIMESTAMP(6)           not null,
    UPDATED_AT                  TIMESTAMP(6),
    LAST_SUCCESS_TRANSACTION_AT TIMESTAMP(6),
    ASSIGNED_EMPLOYEE_ID        NUMBER(10)
        constraint FK_MERCHANT_EMPLOYEE
            references BNI_REVIVE.EMPLOYEE,
    CURRENT_CYCLE_NUMBER        NUMBER(5)  default 0   not null,
    USERNAME                    VARCHAR2(50)
        constraint UQ_MERCHANT_USERNAME
            unique,
    PASSWORD_HASH               VARCHAR2(255),
    IS_ACTIVE                   CHAR       default 'Y' not null
        constraint CK_MERCHANT_ACTIVE
            check (is_active IN ('Y', 'N'))
)
    /

create table BNI_REVIVE.DORMANCY_HISTORY
(
    DORMANCY_HISTORY_ID NUMBER(10) generated always as identity
        constraint PK_DORMANCY_HISTORY
            primary key,
    MERCHANT_ID         NUMBER(10)           not null
        constraint FK_DORMANCY_MERCHANT
            references BNI_REVIVE.MERCHANT,
    EVALUATED_AT        TIMESTAMP(6)         not null,
    LAST_TRANSACTION_AT TIMESTAMP(6),
    INACTIVE_DAYS       NUMBER(5)
        constraint CK_DORMANCY_DAYS
            check (inactive_days >= 0),
    PREVIOUS_STATUS     VARCHAR2(20)
        constraint CK_DORMANCY_PREV_STATUS
            check (previous_status IS NULL
                OR previous_status IN ('ACTIVE', 'AT_RISK', 'INACTIVE', 'DORMANT', 'NEVER_ACTIVE')),
    CURRENT_STATUS      VARCHAR2(20)         not null
        constraint CK_DORMANCY_STATUS
            check (current_status IN ('ACTIVE', 'AT_RISK', 'INACTIVE', 'DORMANT', 'NEVER_ACTIVE')),
    DETECTION_SOURCE    VARCHAR2(30),
    CREATED_AT          TIMESTAMP(6)         not null,
    UPDATED_AT          TIMESTAMP(6),
    JOB_LOG_ID          NUMBER(10)
        constraint FK_DORMANCY_JOB
            references BNI_REVIVE.JOB_LOG,
    CYCLE_NUMBER        NUMBER(5)  default 0 not null
)
    /

create table BNI_REVIVE.QRIS_TRANSACTION
(
    TRANSACTION_ID     NUMBER(10) generated always as identity
        constraint PK_QRIS_TRANSACTION
            primary key,
    MERCHANT_ID        NUMBER(10)    not null
        constraint FK_TRANSACTION_MERCHANT
            references BNI_REVIVE.MERCHANT,
    TRANSACTION_REF    VARCHAR2(50)  not null
        constraint UQ_TRANSACTION_REF
            unique,
    TRANSACTION_AMOUNT NUMBER(15, 2) not null
        constraint CK_TRANSACTION_AMOUNT
            check (transaction_amount >= 0),
    TRANSACTION_AT     TIMESTAMP(6)  not null,
    TRANSACTION_STATUS VARCHAR2(20)  not null
        constraint CK_TRANSACTION_STATUS
            check (transaction_status IN ('SUCCESS', 'FAILED', 'PENDING')),
    CHANNEL            VARCHAR2(30),
    CREATED_AT         TIMESTAMP(6)  not null
)
    /

create index BNI_REVIVE.IDX_QRIS_MERCHANT_STATUS_AT
    on BNI_REVIVE.QRIS_TRANSACTION (MERCHANT_ID, TRANSACTION_STATUS, TRANSACTION_AT)
    /

create table BNI_REVIVE.REACTIVATION
(
    REACTIVATION_ID NUMBER(10) generated always as identity
        constraint PK_REACTIVATION
            primary key,
    MERCHANT_ID     NUMBER(10)           not null
        constraint FK_REACTIVATION_MERCHANT
            references BNI_REVIVE.MERCHANT,
    EMPLOYEE_ID     NUMBER(10)
        constraint FK_REACTIVATION_EMPLOYEE
            references BNI_REVIVE.EMPLOYEE,
    INACTIVE_REASON VARCHAR2(100)
        constraint CK_REACTIVATION_INACTIVE_REASON
            check (INACTIVE_REASON IS NULL
                OR INACTIVE_REASON IN (
                                       'TUNAI',
                                       'QRIS_BANK_LAIN',
                                       'KENDALA_TEKNIS',
                                       'KENDALA_SETTLEMENT',
                                       'BELUM_PAHAM',
                                       'USAHA_TUTUP',
                                       'BELUM_PERNAH_TRANSAKSI'
                    )),
    ACTION_TAKEN    VARCHAR2(255),
    FOLLOW_UP_AT    TIMESTAMP(6),
    STATUS          VARCHAR2(20)         not null
        constraint CK_REACTIVATION_STATUS
            check (status IN ('PENDING', 'CONTACTED', 'SCHEDULED', 'COMPLETED', 'FAILED', 'CANCELLED')),
    COMPLETED_AT    TIMESTAMP(6),
    NOTES           VARCHAR2(500),
    CREATED_AT      TIMESTAMP(6)         not null,
    UPDATED_AT      TIMESTAMP(6),
    CYCLE_NUMBER    NUMBER(5)  default 0 not null
)
    /