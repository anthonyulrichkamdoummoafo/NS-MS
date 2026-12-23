# NS-MS — School Management System

Phase 1–2 scaffold: authentication, academic years/classes, subjects with per-class coefficients, and permanent student IDs (`YYYY-NNNN`).

## Stack

- **Frontend:** React + Vite + TypeScript + TanStack Query
- **Backend:** Java 17 + Spring Boot + Security (JWT) + JPA + Flyway
- **Database:** MySQL (XAMPP)

## Prerequisites

- JDK 17+
- Node.js 18+
- XAMPP MySQL running on `localhost:3306`
- Database `nsms` (created automatically if missing)

## Backend

```bash
cd backend
.\mvnw.cmd spring-boot:run
```

API: `http://localhost:8181`

Before the first start, set your own secrets (PowerShell):

```powershell
$env:NSMS_JWT_SECRET = '<32+ random characters>'
$env:NSMS_ADMIN_PASSWORD = '<10+ characters, first start only>'
```

The first administrator is `admin`. Change the password any time from the Profile page.

## Frontend

```bash
cd frontend
npm install
npm run dev
```

UI: `http://localhost:5173`

## Key rules

- Student ID format: `2026-0001` (academic year `startYear` + sequence). Permanent; never edited.
- Subjects are global; coefficients are set per class via `/api/classes/{id}/subjects`.
