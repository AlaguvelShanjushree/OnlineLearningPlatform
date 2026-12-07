# Database Scripts & Migration Guide

The existing `ONLINE_LEARNING` Oracle schema already contains the 13 core tables, 4 reporting views, `COURSE_COMPLETION` function, `GENERATE_MONTHLY_PAYOUT` procedure, `TRG_VALIDATE_COUPON` trigger, and `TRG_ISSUE_CERTIFICATE` trigger.

## Optional Additive Migration Scripts

None of these scripts are run automatically by the Spring Boot application (`spring.jpa.hibernate.ddl-auto=none`). Review and run them manually in SQL*Plus or SQL Developer after taking a backup:

1. `migration_scripts/001_add_application_auth_and_quiz_support.sql`
   - Adds `APP_USERS` (BCrypt password hashes + `ADMIN`/`INSTRUCTOR`/`LEARNER` roles linked to `LEARNERS` and `INSTRUCTORS`).
   - Adds `QUIZ_QUESTIONS` (multiple-choice questions for interactive quizzes).
2. `migration_scripts/002_safe_payout_guard.sql`
   - Adds `WHERE IP.PAYOUT_STATUS <> 'PAID'` to `GENERATE_MONTHLY_PAYOUT` so re-running monthly payout generation never overwrites already `PAID` payout records.
3. `migration_scripts/003_seed_sample_app_users.sql`
   - Idempotently seeds sample `ADMIN`, `INSTRUCTOR` (`arun@example.com`), and `LEARNER` (`anand@example.com`) accounts into `APP_USERS` (run only after `001`).
4. `migration_scripts/004_standardize_utc_timestamps.sql`
   - Standardizes `TIMESTAMP(6)` column defaults, `TRG_ISSUE_CERTIFICATE`, and `GENERATE_MONTHLY_PAYOUT` to use `SYS_EXTRACT_UTC(SYSTIMESTAMP)` so Oracle-generated timestamps match Hibernate's UTC convention (includes commented/approval-gated historical timestamp remediation).
5. `migration_scripts/005_certificate_status_and_refund_policy.sql`
   - Optional additive migration adding `CERTIFICATE_STATUS`, `REVOKED_AT`, and `REVOCATION_REASON` to `CERTIFICATES` (run only if formal post-completion certificate revocation is approved).

## Read-Only Verification

Run `verification_queries/verify_schema.sql` in SQL*Plus / SQL Developer to check table row counts, view output, and migration status.
