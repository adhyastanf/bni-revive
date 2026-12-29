-- One-time backfill for MERCHANT.LAST_SUCCESS_TRANSACTION_AT.
-- Baseline: db/DDL_EXISTING.sql. Review and back up the database before applying.
-- This script is NOT auto-executed and is NOT part of the Dormancy Job.
--
-- After the refactoring, the column is maintained when a SUCCESS transaction is
-- recorded. Existing merchant data is synchronized once from QRIS_TRANSACTION:
--   - merchants with SUCCESS transactions get MAX(TRANSACTION_AT)
--   - merchants without any SUCCESS transaction get NULL
-- The script is idempotent and safe to re-run.

UPDATE BNI_REVIVE.MERCHANT m
SET m.LAST_SUCCESS_TRANSACTION_AT = (
    SELECT MAX(t.TRANSACTION_AT)
    FROM BNI_REVIVE.QRIS_TRANSACTION t
    WHERE t.MERCHANT_ID = m.MERCHANT_ID
      AND t.TRANSACTION_STATUS = 'SUCCESS'
);

COMMIT;
