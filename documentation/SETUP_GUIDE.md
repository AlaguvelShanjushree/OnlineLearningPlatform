# Setup & Execution Guide — Online Learning Platform

This guide explains how to configure, run, and verify the **Online Learning Platform – Course Enrolment & Instructor Payout System** on Windows.

---

## 1. Prerequisites

| Tool | Verified Version | Notes |
|---|---|---|
| Java JDK | `23.0.1` | `C:\Program Files\Java\jdk-23` |
| Apache Maven | `3.10.2` | `D:\apache-maven-3.10.2-bin\apache-maven-3.10.2` |
| Node.js & npm | `v20.16.0` / `10.8.1` | Frontend build & dev server |
| Oracle Database | `Oracle AI Database 26ai Free` (`23.26.3.0.0`) | Host `127.0.0.1`, Port `1521`, Service `freepdb1` |

---

## 2. Environment Variables (Required)

Never put database passwords in source files. Set `ONLINE_LEARNING_DB_PASSWORD` in your Windows User environment variables:

```powershell
[Environment]::SetEnvironmentVariable("ONLINE_LEARNING_DB_PASSWORD", "YOUR_ORACLE_PASSWORD", "User")
```

For the current PowerShell terminal session, load it with:

```powershell
$env:ONLINE_LEARNING_DB_PASSWORD = [Environment]::GetEnvironmentVariable("ONLINE_LEARNING_DB_PASSWORD", "User")
$env:JAVA_HOME = "C:\Program Files\Java\jdk-23"
```

Optional overrides (defaults are already configured in `backend/src/main/resources/application.properties`):
- `APP_JWT_SECRET`: 32+ character signing key for JWT tokens
- `APP_CORS_ALLOWED_ORIGINS`: default `http://localhost:3000,http://localhost:5173`
- `SERVER_PORT`: default `8080`

Frontend `.env` (`frontend/.env`):
```env
VITE_API_BASE_URL=http://localhost:8080/api
```

---

## 3. Database Setup & Optional Migrations

Your existing `ONLINE_LEARNING` schema (13 core tables, 4 views, `COURSE_COMPLETION`, `GENERATE_MONTHLY_PAYOUT`, `TRG_VALIDATE_COUPON`, `TRG_ISSUE_CERTIFICATE`) is preserved untouched (`spring.jpa.hibernate.ddl-auto=none`).

To enable **JWT login/registration (`APP_USERS`)** and **MCQ quiz questions (`QUIZ_QUESTIONS`)**, review and run the additive scripts manually in SQL*Plus or SQL Developer:

1. `database/migration_scripts/001_add_application_auth_and_quiz_support.sql`
2. `database/migration_scripts/002_safe_payout_guard.sql` *(recommended: prevents `GENERATE_MONTHLY_PAYOUT` from overwriting already `PAID` rows)*
3. `database/migration_scripts/003_seed_sample_app_users.sql` *(creates demo login accounts for Admin, Instructor 1, and Learner 1)*

---

## 4. Running the Backend (Spring Boot)

```powershell
$env:ONLINE_LEARNING_DB_PASSWORD = [Environment]::GetEnvironmentVariable("ONLINE_LEARNING_DB_PASSWORD", "User")
$env:JAVA_HOME = "C:\Program Files\Java\jdk-23"
cd c:\Users\Shanj\Desktop\OnlineLearningPlatform\backend

# Build JAR & run all unit + Oracle integration tests
D:\apache-maven-3.10.2-bin\apache-maven-3.10.2\bin\mvn.cmd clean package

# Start backend server on http://localhost:8080
& "C:\Program Files\Java\jdk-23\bin\java.exe" -jar target\online-learning-backend-1.0.0.jar
```

Verify the backend and Oracle connection:
```powershell
Invoke-RestMethod http://127.0.0.1:8080/api/courses
Invoke-RestMethod http://127.0.0.1:8080/api/categories
```

---

## 5. Running the Frontend (React + Vite)

Open a second PowerShell terminal:

```powershell
cd c:\Users\Shanj\Desktop\OnlineLearningPlatform\frontend
npm install
npm run dev -- --port 3000
```

Open **`http://localhost:3000`** in your browser.
