# REST API Documentation

Base URL: `http://localhost:8080/api`  
Authentication: Bearer JWT (`Authorization: Bearer <token>`)

---

## 1. Authentication (`/api/auth`)

| Method | Endpoint | Auth | Description |
|---|---|---|---|
| `POST` | `/api/auth/register` | Public | Register a new Learner (`firstName`, `lastName`, `email`, `password`) and return JWT |
| `POST` | `/api/auth/login` | Public | Authenticate user (`email`, `password`) and return JWT + role + IDs |
| `GET` | `/api/auth/me` | Authenticated | Return current authenticated user profile |

---

## 2. Public & Admin Catalog (`/api/categories`, `/api/courses`, `/api/lessons`)

| Method | Endpoint | Roles | Description |
|---|---|---|---|
| `GET` | `/api/categories` | Public | List all `ACTIVE` categories |
| `GET/POST/PUT/DELETE` | `/api/admin/categories` | `ADMIN` | Paginated search, create, update, deactivate categories |
| `GET` | `/api/courses` | Public | Paginated course catalogue (`status`, `categoryId`, `instructorId`, `minPrice`, `maxPrice`, `search`, `page`, `size`, `sort`) |
| `GET` | `/api/courses/details` | Public | Read `V_COURSE_DETAILS` Oracle view |
| `GET` | `/api/courses/{id}` | Public | Course details DTO |
| `POST/PUT/DELETE` | `/api/courses` | `ADMIN`, `INSTRUCTOR` | Create, update, deactivate course (instructors restricted to own courses) |
| `GET` | `/api/courses/{courseId}/lessons` | Public | Ordered syllabus lessons for a course |
| `POST/PUT/DELETE` | `/api/lessons` | `ADMIN`, `INSTRUCTOR` | Create, update, delete lessons (ownership enforced) |

---

## 3. Users (`/api/learners`, `/api/instructors`)

| Method | Endpoint | Roles | Description |
|---|---|---|---|
| `GET/POST/PUT/DELETE` | `/api/admin/learners` | `ADMIN` | Paginated search, create, update, deactivate learners |
| `GET/PUT` | `/api/learners/{id}` | `ADMIN`, Self `LEARNER` | View or update learner profile |
| `GET/POST/PUT/DELETE` | `/api/admin/instructors` | `ADMIN` | Paginated search, create, update, deactivate instructors |
| `GET` | `/api/instructors/{id}` | `ADMIN`, Self `INSTRUCTOR` | View instructor profile & `revenueSharePct` |
| `GET` | `/api/instructors/{id}/learners` | `ADMIN`, Self `INSTRUCTOR` | View enrolled learners & completion % for instructor's courses |

---

## 4. Coupons, Enrolments & Payments

| Method | Endpoint | Roles | Description |
|---|---|---|---|
| `GET` | `/api/coupons/validate?code=...&courseId=...` | Authenticated | Preview coupon discount without modifying `TIMES_USED` |
| `GET/POST/PUT` | `/api/admin/coupons` | `ADMIN` | Manage promotional coupons |
| `POST` | `/api/enrolments` | `ADMIN`, Self `LEARNER` | Enrol in course; Oracle trigger `TRG_VALIDATE_COUPON` validates coupon & increments usage; creates `PAYMENTS` row |
| `GET` | `/api/enrolments` | `ADMIN` | Paginated filterable list of all enrolments |
| `GET` | `/api/enrolments/learner/{learnerId}` | `ADMIN`, Self `LEARNER` | Learner's enrolled courses with completion % |
| `GET` | `/api/enrolments/course/{courseId}` | `ADMIN`, Course `INSTRUCTOR` | Enrolments for a course |
| `GET` | `/api/payments` | `ADMIN` | Paginated payments (`status` filter) |
| `PUT` | `/api/payments/{id}/refund` | `ADMIN` | Refund a `SUCCESS` payment (`refundAmount <= paymentAmount`) |

---

## 5. Progress, Quizzes & Certificates

| Method | Endpoint | Roles | Description |
|---|---|---|---|
| `POST` | `/api/progress` | `ADMIN`, Self `LEARNER` | Update lesson completion (`0..100`); fires Oracle `TRG_ISSUE_CERTIFICATE` on `100%` |
| `GET` | `/api/progress/learner/{learnerId}` | `ADMIN`, Self `LEARNER` | Lesson progress list + `V_LEARNER_COURSE_COMPLETION` rows |
| `GET` | `/api/progress/learner/{learnerId}/course/{courseId}` | `ADMIN`, Self `LEARNER` | Completion % from `COURSE_COMPLETION(?, ?)` + certificate status |
| `GET` | `/api/courses/{courseId}/quizzes` | Authenticated | List quizzes for a course |
| `POST` | `/api/quizzes` | `ADMIN`, Course `INSTRUCTOR` | Create quiz |
| `GET/POST` | `/api/quizzes/{quizId}/questions` | Authenticated / Instructor+Admin | List or add MCQ questions (`QUIZ_QUESTIONS`) |
| `POST/GET` | `/api/quizzes/{quizId}/attempts` | `ADMIN`, Self `LEARNER` | Submit quiz attempt (answers or `marksObtained`) and view attempt history |
| `GET` | `/api/certificates/learner/{learnerId}` | `ADMIN`, Self `LEARNER` | List learner's earned certificates |
| `GET` | `/api/certificates/verify/{certificateNumber}` | Public | Publicly verify a certificate by number |

---

## 6. Instructor Payouts, Dashboards & Admin Reports

| Method | Endpoint | Roles | Description |
|---|---|---|---|
| `GET` | `/api/payouts` | `ADMIN` | Paginated payouts (`PENDING`, `PAID`, `FAILED`) |
| `GET` | `/api/payouts/details` | `ADMIN` | Read `V_INSTRUCTOR_PAYOUT_DETAILS` view |
| `GET` | `/api/payouts/instructor/{instructorId}` | `ADMIN`, Self `INSTRUCTOR` | Instructor's payout history |
| `GET` | `/api/payouts/preview?month=YYYY-MM-DD` | `ADMIN` | Read-only monthly payout calculation preview |
| `POST` | `/api/payouts/generate` | `ADMIN` | Guarded call to `GENERATE_MONTHLY_PAYOUT` (returns `409 Conflict` if `PAID` rows exist) |
| `PUT` | `/api/payouts/{id}/mark-paid` | `ADMIN` | Transition `PENDING`/`FAILED` payout to `PAID` |
| `GET` | `/api/dashboard/admin` | `ADMIN` | Admin KPIs, charts, and recent enrolments |
| `GET` | `/api/dashboard/instructor/{id}` | `ADMIN`, Self `INSTRUCTOR` | Instructor KPIs & course performance |
| `GET` | `/api/dashboard/learner/{id}` | `ADMIN`, Self `LEARNER` | Learner KPIs, completions, and recent activity |
| `GET` | `/api/reports/{reportName}` | `ADMIN` | `monthly-enrolments`, `course-revenue`, `instructor-earnings`, `monthly-payouts`, `pending-payouts`, `learner-progress`, `popular-courses` |

---

## 7. Oracle Error Translation (`ApiExceptionHandler`)

- `ORA-20001` → `400 Bad Request`: `"Coupon is inactive."`
- `ORA-20002` → `400 Bad Request`: `"Coupon is expired or not yet valid."`
- `ORA-20003` → `400 Bad Request`: `"Coupon usage limit has been exceeded."`
- `ORA-20004` → `400 Bad Request`: `"Single-use coupon has already been used."`
- `ORA-00001` → `409 Conflict`: Clear duplicate message (`UQ_LEARNER_COURSE`, `UQ_COURSE_LESSON_ORDER`, `UQ_INSTRUCTOR_MONTH`, etc.)
- `ORA-00942` → `503 Service Unavailable`: Prompts running `001_add_application_auth_and_quiz_support.sql` if `APP_USERS` or `QUIZ_QUESTIONS` has not yet been created.
