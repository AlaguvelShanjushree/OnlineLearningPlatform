# Online Learning Platform – Course Enrolment & Instructor Payout System

Full-stack EdTech platform built with **React 18**, **Spring Boot 3.4 (Java 23)**, and **Oracle AI Database 26ai Free** (`ONLINE_LEARNING` schema).

## Project Structure

- `backend/` — Spring Boot REST API, Spring Security + JWT, JPA entities, Oracle `JdbcTemplate` analytics, and JUnit + Oracle integration tests.
- `frontend/` — Vite + React application with Public, Admin, Instructor, and Learner portals.
- `database/` — Additive SQL migration scripts (`001`–`003`) and read-only verification queries.
- `documentation/` — Complete setup, API, and architecture documentation:
  - [Setup & Execution Guide](documentation/SETUP_GUIDE.md)
  - [REST API Documentation](documentation/API_DOCUMENTATION.md)
  - [Project & Architecture Documentation](documentation/PROJECT_DOCUMENTATION.md)

## Quick Start

1. Ensure `ONLINE_LEARNING_DB_PASSWORD` is set in Windows User environment variables.
2. Run the optional migration scripts in `database/migration_scripts/` (`001`, `002`, `003`) in SQL*Plus / SQL Developer if you want live JWT login (`APP_USERS`) and MCQ questions (`QUIZ_QUESTIONS`).
3. Start the backend from `backend/` (`java -jar target/online-learning-backend-1.0.0.jar`).
4. Start the frontend from `frontend/` (`npm run dev -- --port 3000`) and open `http://localhost:3000`.
