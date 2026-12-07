# Project Documentation — Online Learning Platform

## 1. System Overview

**EduVerse Pro (Online Learning Platform – Course Enrolment & Instructor Payout System)** is a full-stack enterprise EdTech web application built on **React 18**, **Spring Boot 3.4 (Java 23)**, and **Oracle AI Database 26ai Free**, designed to scale across **600+ courses**, **200+ instructors**, and **80,000+ learners**.

### Architecture Layers
- **Presentation Layer (`frontend/`)**: React 18 SPA with React Router v6, Axios interceptors, JWT `AuthContext`, responsive Blue/Purple/White EdTech UI, and role-based portals for Public visitors, Learners, Instructors, and Administrators.
- **API & Security Layer (`backend/controller`, `backend/security`, `backend/config`, `backend/exception`)**: Stateless JWT authentication (`BCrypt` password hashing), role- and ownership-based authorization, Bean Validation, DTO-only endpoints, and Oracle error translation (`ApiExceptionHandler`).
- **Business & Data Layer (`backend/service`, `backend/repository`, `backend/entity`)**: Transactional Spring Boot services integrating Spring Data JPA (13 existing Oracle tables + `APP_USERS` + `QUIZ_QUESTIONS`) and Spring `JdbcTemplate` (4 Oracle views, `COURSE_COMPLETION`, `GENERATE_MONTHLY_PAYOUT`, dashboards, and 7 Admin reports).
- **Database Layer (`Oracle ONLINE_LEARNING`)**: Existing schema preserved untouched with PL/SQL triggers (`TRG_VALIDATE_COUPON`, `TRG_ISSUE_CERTIFICATE`), function (`COURSE_COMPLETION`), and procedure (`GENERATE_MONTHLY_PAYOUT`).

---

## 2. Database Architecture & Integration

### Existing 13 Tables Preserved
1. `CATEGORIES` — Course categories (`ACTIVE`, `INACTIVE`)
2. `INSTRUCTORS` — Instructor profiles & `REVENUE_SHARE_PCT` (`0..100`)
3. `LEARNERS` — Student profiles & registration timestamps
4. `COURSES` — Course catalog (`ACTIVE`, `INACTIVE`, `DRAFT`)
5. `LESSONS` — Ordered course modules (`UQ_COURSE_LESSON_ORDER`)
6. `COUPONS` — Promotional discount codes (`SINGLE_USE`, `USAGE_LIMIT`, `TIMES_USED`)
7. `ENROLMENTS` — Student course enrolments with `ORIGINAL_AMOUNT`, `DISCOUNT_AMOUNT`, `FINAL_AMOUNT`
8. `PAYMENTS` — Payment transactions (`UPI`, `CARD`, `NET_BANKING`; `PENDING`, `SUCCESS`, `FAILED`, `REFUNDED`)
9. `LESSON_PROGRESS` — Per-lesson completion percentage (`0..100`)
10. `QUIZZES` — Course quizzes (`TOTAL_MARKS`, `PASSING_MARKS`, `MAX_ATTEMPTS`)
11. `QUIZ_ATTEMPTS` — Learner quiz scores (`0..100`)
12. `CERTIFICATES` — Automatically issued completion certificates (`UQ_CERTIFICATE_LEARNER_COURSE`)
13. `INSTRUCTOR_PAYOUTS` — Monthly instructor payout ledger (`PENDING`, `PAID`, `FAILED`; `UQ_INSTRUCTOR_MONTH`)

### PL/SQL Objects & Views Reused
- **Views**: `V_COURSE_DETAILS`, `V_INSTRUCTOR_PAYOUT_DETAILS`, `V_LEARNER_COURSE_COMPLETION`, `V_LEARNER_ENROLMENTS`
- **Function `COURSE_COMPLETION(P_LEARNER_ID, P_COURSE_ID)`**: Computes `ROUND((completed_lessons / total_lessons) * 100, 2)`.
- **Trigger `TRG_VALIDATE_COUPON`**: Validates coupon dates, status, usage limit, and single-use flag on `ENROLMENTS` insert, and increments `COUPONS.TIMES_USED`.
- **Trigger `TRG_ISSUE_CERTIFICATE`**: Compound trigger firing on `UPDATE OF COMPLETION_PCT` on `LESSON_PROGRESS`. The backend inserts new progress rows at `0%` first and then updates to `100%` so Oracle's trigger automatically generates the certificate when all course lessons are completed.
- **Procedure `GENERATE_MONTHLY_PAYOUT(P_PAYOUT_MONTH)`**: Aggregates `SUCCESS` and `REFUNDED` payments per instructor for the month and merges into `INSTRUCTOR_PAYOUTS`.

### Payout Safety Design
Because `GENERATE_MONTHLY_PAYOUT` updates matching `(INSTRUCTOR_ID, PAYOUT_MONTH)` rows without checking `PAYOUT_STATUS <> 'PAID'`, `PayoutService.generateMonthlyPayout` checks `INSTRUCTOR_PAYOUTS` first and blocks generation with `409 Conflict` whenever `'PAID'` records exist for that month. An additive PL/SQL fix is provided in `database/migration_scripts/002_safe_payout_guard.sql`.

---

## 3. Core Business Workflows

1. **Learner Registration & Login**: Validates unique email, inserts `LEARNERS` + BCrypt-hashed `APP_USERS` (`LEARNER` role), issues JWT token.
2. **Course Enrolment & Payment**: Checks duplicate enrolment and `ACTIVE` course status, computes discount preview, inserts `ENROLMENTS` (letting Oracle `TRG_VALIDATE_COUPON` enforce validity & increment `TIMES_USED`), and creates the `PAYMENTS` record (`SUCCESS`).
3. **Learning Progress & Certificates**: `ProgressService` updates `LESSON_PROGRESS` (always triggering `UPDATE OF COMPLETION_PCT`), refreshes `ENROLMENTS.STATUS = 'COMPLETED'` when `COURSE_COMPLETION` reaches `100`, and retrieves the trigger-generated certificate.
4. **Quizzes & Attempts**: Enforces enrolment and `MAX_ATTEMPTS`, auto-grades MCQ answers when `QUIZ_QUESTIONS` rows exist (or accepts direct score within `0..totalMarks` / `100`), and records `QUIZ_ATTEMPTS`.
5. **Instructor Payouts**: Read-only preview (`GET /api/payouts/preview`), guarded monthly generation (`POST /api/payouts/generate`), and Admin confirmation (`PUT /api/payouts/{id}/mark-paid` setting `PAID_AT`).
6. **Admin Reports**: 7 live Oracle SQL/view reports (`monthly-enrolments`, `course-revenue`, `instructor-earnings`, `monthly-payouts`, `pending-payouts`, `learner-progress`, `popular-courses`) with CSV export in the UI.

---

## 4. Security & Role Matrix

| Capability | Public | Learner | Instructor | Admin |
|---|---|---|---|---|
| Browse courses, categories & verify certificates | Yes | Yes | Yes | Yes |
| Register / Login (`/api/auth/*`) | Yes | Yes | Yes | Yes |
| Enrol, view lessons, update progress, take quizzes, certificates | — | Own only | — | Yes |
| Create/update courses, lessons & quizzes; view learners & payouts | — | — | Own courses/payouts | Yes |
| Manage learners, instructors, categories, payments, payouts & reports | — | — | — | Yes |

---

## 5. Frontend Page Map (35 Pages)

- **Public (7)**: Home (`/`), About (`/about`), Course Catalogue (`/courses`), Course Details (`/courses/:id`), Login (`/login`), Register (`/register`), Certificate Verification (`/certificates/verify/:certificateNumber`).
- **Admin (10)**: Dashboard (`/admin`), Learners (`/admin/learners`), Instructors (`/admin/instructors`), Categories (`/admin/categories`), Courses (`/admin/courses`), Enrolments (`/admin/enrolments`), Payments (`/admin/payments`), Instructor Payouts (`/admin/payouts`), Reports & Analytics (`/admin/reports`), Settings & Coupons (`/admin/settings`).
- **Instructor (9)**: Dashboard (`/instructor`), My Courses (`/instructor/courses`), Add Course (`/instructor/courses/new`), Edit Course (`/instructor/courses/:id/edit`), Lessons & Quizzes (`/instructor/lessons`), Enrolled Learners (`/instructor/learners`), Earnings (`/instructor/earnings`), Payout History (`/instructor/payouts`), Profile (`/instructor/profile`).
- **Learner (9)**: Dashboard (`/learner`), Browse Courses (`/learner/browse`), My Courses (`/learner/courses`), Course Learning Page (`/learner/courses/:courseId`), Lesson Viewer (`/learner/courses/:courseId/lessons/:lessonId`), Learning Progress (`/learner/progress`), Quizzes (`/learner/quizzes` & `/learner/courses/:courseId/quizzes`), My Certificates (`/learner/certificates`), Profile (`/learner/profile`).

---

## 6. Key Implementation Decisions & Test Summary

1. **Hibernate 6 + Oracle `TIMESTAMP(6)`**: Configured `hibernate.type.preferred_instant_jdbc_type=TIMESTAMP` so `java.time.Instant` maps cleanly to Oracle `TIMESTAMP(6)` columns without `ORA-18716`.
2. **DTO-Only APIs & Pagination**: All endpoints accept/return Java `record` DTOs and use Spring Data `Pageable` (`VIA_DTO` serialization) for 80,000+ learner scalability.
3. **Verified Test Suite (`17/17` Passing)**: `OracleIntegrationTest` (5), `WorkflowIntegrationTest` (5), `EnrolmentServiceTest` (3), and `PayoutServiceTest` (4) all pass against the live Oracle 26ai database (`mvn package`), and `vite build` builds the React production bundle cleanly.
