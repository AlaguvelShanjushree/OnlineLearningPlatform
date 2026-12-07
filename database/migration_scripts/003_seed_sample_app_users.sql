-- Optional manual seed script for APP_USERS (run ONLY AFTER 001_add_application_auth_and_quiz_support.sql).
-- Uses MERGE so running it multiple times never inserts duplicate accounts.
-- Sample password for all three demo accounts: Password@123

MERGE INTO APP_USERS U
USING (SELECT 'admin@example.com' AS EMAIL FROM DUAL) S
ON (LOWER(U.EMAIL) = S.EMAIL)
WHEN NOT MATCHED THEN
    INSERT (EMAIL, PASSWORD_HASH, ROLE, LEARNER_ID, INSTRUCTOR_ID, ACTIVE)
    VALUES ('admin@example.com', '$2a$10$BbDmnfIJBArShCgDiqbdae9UuX.PgDPbF3Cw.I9Uo6jsQ5MMcyEhm', 'ADMIN', NULL, NULL, 'Y');

MERGE INTO APP_USERS U
USING (SELECT 'arun@example.com' AS EMAIL FROM DUAL) S
ON (LOWER(U.EMAIL) = S.EMAIL)
WHEN NOT MATCHED THEN
    INSERT (EMAIL, PASSWORD_HASH, ROLE, LEARNER_ID, INSTRUCTOR_ID, ACTIVE)
    VALUES ('arun@example.com', '$2a$10$BbDmnfIJBArShCgDiqbdae9UuX.PgDPbF3Cw.I9Uo6jsQ5MMcyEhm', 'INSTRUCTOR', NULL, 1, 'Y');

MERGE INTO APP_USERS U
USING (SELECT 'anand@example.com' AS EMAIL FROM DUAL) S
ON (LOWER(U.EMAIL) = S.EMAIL)
WHEN NOT MATCHED THEN
    INSERT (EMAIL, PASSWORD_HASH, ROLE, LEARNER_ID, INSTRUCTOR_ID, ACTIVE)
    VALUES ('anand@example.com', '$2a$10$BbDmnfIJBArShCgDiqbdae9UuX.PgDPbF3Cw.I9Uo6jsQ5MMcyEhm', 'LEARNER', 1, NULL, 'Y');

COMMIT;
