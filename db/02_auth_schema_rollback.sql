-- Rollback for db/02_auth_schema.sql. Review before use.
-- Only use against the baseline on which 02_auth_schema.sql was applied, where
-- the listed auth objects were absent beforehand. Oracle does not track which
-- migration created a column. This script refuses to drop populated fields.
-- Remove constraints from later migrations first. Oracle DDL commits implicitly.

SET SERVEROUTPUT ON

DECLARE
    l_count NUMBER;
    l_non_null NUMBER;

    PROCEDURE assert_column_empty(p_table_name IN VARCHAR2, p_column_name IN VARCHAR2) IS
        l_column_count NUMBER;
        l_value_count NUMBER;
    BEGIN
        SELECT COUNT(*) INTO l_column_count
          FROM USER_TAB_COLUMNS
         WHERE TABLE_NAME = UPPER(p_table_name)
           AND COLUMN_NAME = UPPER(p_column_name);
        IF l_column_count > 0 THEN
            EXECUTE IMMEDIATE 'SELECT COUNT(*) FROM ' || DBMS_ASSERT.SIMPLE_SQL_NAME(UPPER(p_table_name)) ||
                              ' WHERE ' || DBMS_ASSERT.SIMPLE_SQL_NAME(UPPER(p_column_name)) || ' IS NOT NULL'
                INTO l_value_count;
            IF l_value_count > 0 THEN
                RAISE_APPLICATION_ERROR(-20002,
                    'Rollback stopped: ' || UPPER(p_table_name) || '.' || UPPER(p_column_name) || ' has data.');
            END IF;
        END IF;
    END;

    PROCEDURE drop_column_if_present(p_table_name IN VARCHAR2, p_column_name IN VARCHAR2) IS
        l_column_count NUMBER;
    BEGIN
        SELECT COUNT(*) INTO l_column_count
          FROM USER_TAB_COLUMNS
         WHERE TABLE_NAME = UPPER(p_table_name)
           AND COLUMN_NAME = UPPER(p_column_name);
        IF l_column_count > 0 THEN
            EXECUTE IMMEDIATE 'ALTER TABLE ' || DBMS_ASSERT.SIMPLE_SQL_NAME(UPPER(p_table_name)) ||
                              ' DROP COLUMN ' || DBMS_ASSERT.SIMPLE_SQL_NAME(UPPER(p_column_name));
            DBMS_OUTPUT.PUT_LINE('Dropped ' || UPPER(p_table_name) || '.' || UPPER(p_column_name));
        END IF;
    END;
BEGIN
    -- Preflight before any destructive DDL so populated auth data blocks rollback
    -- before the script can become partially applied.
    assert_column_empty('EMPLOYEE', 'USERNAME');
    assert_column_empty('EMPLOYEE', 'PASSWORD_HASH');
    assert_column_empty('EMPLOYEE', 'ROLE_ID');
    assert_column_empty('MERCHANT', 'USERNAME');
    assert_column_empty('MERCHANT', 'PASSWORD_HASH');
    assert_column_empty('MERCHANT', 'IS_ACTIVE');

    SELECT COUNT(*) INTO l_count FROM USER_TABLES WHERE TABLE_NAME = 'ROLE';
    IF l_count > 0 THEN
        EXECUTE IMMEDIATE 'SELECT COUNT(*) FROM ROLE' INTO l_count;
        IF l_count > 0 THEN
            RAISE_APPLICATION_ERROR(-20001, 'Rollback stopped: ROLE contains rows.');
        END IF;
    END IF;

    SELECT COUNT(*) INTO l_count
      FROM USER_TAB_COLUMNS
     WHERE TABLE_NAME = 'EMPLOYEE'
       AND COLUMN_NAME = 'BRANCH_ID'
       AND NULLABLE = 'Y';
    IF l_count > 0 THEN
        SELECT COUNT(*) INTO l_non_null FROM EMPLOYEE WHERE BRANCH_ID IS NULL;
        IF l_non_null > 0 THEN
            RAISE_APPLICATION_ERROR(-20003,
                'Rollback stopped: EMPLOYEE.BRANCH_ID contains NULL values.');
        END IF;
    END IF;

    drop_column_if_present('EMPLOYEE', 'USERNAME');
    drop_column_if_present('EMPLOYEE', 'PASSWORD_HASH');
    drop_column_if_present('EMPLOYEE', 'ROLE_ID');
    drop_column_if_present('MERCHANT', 'USERNAME');
    drop_column_if_present('MERCHANT', 'PASSWORD_HASH');
    drop_column_if_present('MERCHANT', 'IS_ACTIVE');

    -- Restore baseline nullability. The baseline DDL declares BRANCH_ID NOT NULL.
    SELECT COUNT(*) INTO l_count
      FROM USER_TAB_COLUMNS
     WHERE TABLE_NAME = 'EMPLOYEE'
       AND COLUMN_NAME = 'BRANCH_ID'
       AND NULLABLE = 'Y';
    IF l_count > 0 THEN
        EXECUTE IMMEDIATE 'ALTER TABLE EMPLOYEE MODIFY (BRANCH_ID NOT NULL)';
    END IF;

    SELECT COUNT(*) INTO l_count FROM USER_TABLES WHERE TABLE_NAME = 'ROLE';
    IF l_count > 0 THEN
        EXECUTE IMMEDIATE 'DROP TABLE ROLE PURGE';
    END IF;
END;
/
