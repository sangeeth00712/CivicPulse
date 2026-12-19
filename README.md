# CivicPulse

**Geospatial infrastructure reporting and repair tracking for Warangal, India**

CivicPulse lets residents pin a problem on a map, attach a photo and follow the repair through to closure. Administrators verify reports and assign work by department. Maintenance workers document the repair, and the resident decides whether to close the case or request another visit.

[Features](#features) · [Screenshots](#screenshots) · [Architecture](#system-architecture) · [Database](#database-er-diagram) · [Scoring](#priority-scoring-algorithm) · [Installation](#installation) · [Tests](#testing-results)

![Administrator heatmap showing four active reports and an area ranking for Naim Nagar, Warangal, Hanamkonda and Kazipet](docs/screenshots/heatmap.png)

*An administrator can compare nearby clusters on the map with totals for each area. This academic prototype uses demonstration records and has no connection to an official municipal service.*

## Features

| Portal | What users can do |
| --- | --- |
| Citizen | Submit a geotagged report, check for nearby duplicates, follow a tracking ID, compare evidence photos and confirm or reopen a repair. |
| Administrator | Verify or reject complaints, manage workers, assign repairs, review overdue cases, import CSV records and export performance reports. |
| Maintenance worker | View assigned repairs, start work and submit a completion photo with a repair note. |

### Complaint workflow

A complaint moves through `SUBMITTED` → `VERIFIED` → `ASSIGNED` → `IN_PROGRESS` → `RESOLVED` → `CLOSED`.

**Resolved** means the worker has submitted the repair for review. **Closed** means the citizen has accepted it. A citizen can instead provide a reason to reopen the case for reassignment. The timeline records status changes, and the notification bell shows unread updates.

- **Duplicate prevention** — An active report in the same category within 100 metres triggers a warning. Residents can confirm that a nearby problem is separate.
- **Geospatial analysis** — Active reports contribute 1, 2, 3 or 4 heatmap points from Low to Critical. Nearby points can overlap as the map zoom changes. The ranking sums points across all matching areas, including those outside the viewport.
- **Deadline monitoring** — A scheduled check flags overdue active complaints for administrator review.
- **Reporting** — Filter analytics by department and reporting period, download CSV data or print a report to PDF. Analytics uses Indian Standard Time and excludes synthetic records and shortened-deadline demo reports.

## Screenshots

### Citizen reporting

The resident can check the map pin and review a potential duplicate before submitting a new complaint.

![Citizen report form with a pinned location in Hanamkonda and a possible duplicate warning](docs/screenshots/citizen.png)

### Worker assignments

The notification and repair queue share a tracking ID so the worker can identify the correct task.

![Worker portal showing a bench repair assignment and its notification](docs/screenshots/worker.png)

### Administrator analytics

In this example, two of six reports were resolved or closed, giving a **33.3% resolution rate**. Only one completed report had both a deadline and a resolution time. It met its deadline, so the on-time rate is **100% of one measured repair**. Rejected reports are excluded from the resolution-rate denominator.

![Analytics with daily volume, priority distribution and departmental performance](docs/screenshots/analytics.png)

## Technology stack

| Layer | Technologies |
| --- | --- |
| Web client | React 18, React Router 6, Vite 6, Tailwind CSS, Axios |
| Maps | Leaflet, React Leaflet, OpenStreetMap tiles |
| API | Java 21, Spring Boot 3.4.5, Spring Web, Maven |
| Authentication | Spring Security, BCrypt, JWT in an HttpOnly cookie, CSRF protection |
| Persistence | MySQL, Spring Data JPA, Hibernate, JDBC, Flyway |
| Testing | JUnit 5, Spring Boot Test, MockMvc, H2, Vitest, React Testing Library, jsdom |

## System architecture

The local launcher serves the compiled React client through Vite. The browser requests API and health endpoints through the same origin. Spring Security checks access before application services process a request.

```mermaid
flowchart TD
    Browser["Browser · React portals"] -->|"localhost:5173"| Vite["Vite preview"]
    Browser -->|"Map tiles"| OSM["OpenStreetMap"]
    Vite -->|"/api and /actuator"| API["Spring Boot · 127.0.0.1:8080"]
    API --> Security["Spring Security"]
    Security --> Services["Intake, assignments and reporting"]
    Scheduler["Scheduled SLA checks"] --> DB[("MySQL")]
    Services -->|"JPA and JDBC"| DB
    Services -->|"Evidence files"| Storage["Local storage"]
    Flyway["Flyway migrations"] --> DB
```

MySQL holds complaint records, image metadata and workflow history. The backend stores photo files separately in the project’s `storage/` directory by default. Back up both locations to preserve the full evidence trail.

## Database ER diagram

The diagram shows the core complaint relationships. A report can have several assignments over its lifetime. The worker recorded on the issue represents the current assignment.

```mermaid
erDiagram
    users |o--o{ issues : reports
    users |o--o{ issues : handles
    departments ||--o{ issues : owns
    categories ||--o{ issues : classifies
    areas |o--o{ issues : locates
    data_sources ||--o{ issues : supplies
    import_batches |o--o{ issues : imports
    issues ||--o{ assignments : tracks
    issues ||--o{ issue_history : records
    issues ||--o{ issue_images : documents
    issues ||--o{ escalations : triggers
    users ||--o{ notifications : receives
    issues |o--o{ notifications : concerns
```

See the [full ER diagram](database/ER_DIAGRAM.md), [data dictionary](database/DATA_DICTIONARY.md) and [Flyway schema](backend/src/main/resources/db/migration/V1__init_schema.sql) for the complete data model.

## Priority scoring algorithm

CivicPulse estimates priority at intake using category defaults, report wording and the age of the report. Administrators review the evidence before assignment. The [scoring implementation](backend/src/main/java/com/civicpulse/issue/IntakePriority.java) preserves manual overrides.

**Default score = 0.50 × severity + 0.30 × urgency + 0.20 × impact**

1. Start with the category’s severity, urgency and impact values on a 0–100 scale.
2. A hazard phrase such as “live wire”, “open manhole” or “sinkhole” sets severity and urgency to 100. Otherwise, add 5 urgency points per full 24 hours already elapsed at intake, up to 20 extra points.
3. A reference to a school, hospital, college, market, bus stand or railway station adds 30 impact points once. Cap each component at 100.
4. Apply the configured weights, round half up to two decimal places and select the priority band.

| Score | Priority | Default resolution window |
| --- | --- | ---: |
| 75.00–100.00 | Critical | 6 hours |
| 50.00–74.99 | High | 24 hours |
| 25.00–49.99 | Medium | 48 hours |
| 0.00–24.99 | Low | 72 hours |

**Worked example — pothole near a college**

A fresh pothole report starts at 50 severity, 40 urgency and 40 impact. The word “college” raises impact to 70. The calculation gives `0.50 × 50 + 0.30 × 40 + 0.20 × 70 = 51.00`. The report receives **High** priority and a deadline 24 hours after the report time.

The [seed migration](backend/src/main/resources/db/migration/V2__seed_reference_data.sql) defines the default weights and resolution windows. The [SLA policy](backend/src/main/java/com/civicpulse/issue/SlaPolicy.java) preserves existing deadlines and skips synthetic records.

## Installation

These instructions run the full application locally on macOS or Linux. Install Git, JDK 21, Maven, Node.js 22 or newer, npm, MySQL 8 and OpenSSL. Start MySQL and keep ports `5173` and `8080` available.

### 1. Clone the repository

```bash
git clone https://github.com/sangeeth00712/CivicPulse.git
cd CivicPulse
(cd frontend && npm ci)
```

If you already have a configured checkout, keep your existing database and local settings and continue at step 4.

### 2. Create a local database

Run `mysql -u root -p` and execute the following SQL. Replace the password placeholder with a unique local password. The application account needs schema permissions for Flyway migrations.

```sql
CREATE DATABASE civicpulse_db CHARACTER SET utf8mb4;
CREATE USER 'civicpulse'@'localhost' IDENTIFIED BY 'REPLACE_WITH_DB_PASSWORD';
GRANT ALL PRIVILEGES ON civicpulse_db.* TO 'civicpulse'@'localhost';
EXIT;
```

### 3. Configure the application

Create a private `.env` file in the repository root. Use the database password from step 2 and a separate administrator password. Generate a fresh signing secret with `openssl rand -hex 32` and paste the output into the JWT field.

```dotenv
SPRING_DATASOURCE_URL=jdbc:mysql://localhost:3306/civicpulse_db
SPRING_DATASOURCE_USERNAME=civicpulse
SPRING_DATASOURCE_PASSWORD=REPLACE_WITH_DB_PASSWORD
SPRING_JPA_HIBERNATE_DDL_AUTO=none
SPRING_SERVLET_MULTIPART_MAX_FILE_SIZE=5MB
SPRING_SERVLET_MULTIPART_MAX_REQUEST_SIZE=10MB
CIVICPULSE_JWT_SECRET=REPLACE_WITH_GENERATED_SECRET
CIVICPULSE_BOOTSTRAP_ADMINEMAIL=admin@example.com
CIVICPULSE_BOOTSTRAP_ADMINPASSWORD=REPLACE_WITH_ADMIN_PASSWORD
```

Run `chmod 600 .env` and confirm `git check-ignore .env` prints `.env`. Keep credentials, database dumps and uploaded evidence out of Git. The initial administrator is created only when no administrator exists. After the first successful sign-in, remove the two bootstrap entries from `.env`.

### 4. Build and launch

From the repository root, run the [local launcher](civicpulse.mjs).

```bash
node civicpulse.mjs
```

The launcher runs the tests, packages the backend, builds the frontend and starts both services. Flyway applies the schema and reference data on startup. Once readiness checks pass, open [CivicPulse](http://localhost:5173/login). Register a citizen account or sign in as the administrator to create a maintenance worker.

| Command | Purpose |
| --- | --- |
| `node civicpulse.mjs start` | Reuse existing builds after a restart. |
| `node civicpulse.mjs check` | Check the login page, API health, CSRF token and anonymous access restrictions from another terminal. |
| `Ctrl+C` | Stop both application services and leave MySQL running. |

Rebuild with `node civicpulse.mjs` after source changes. The [demonstration guide](CIVICPULSE-GUIDE.md) covers the three-role walkthrough and troubleshooting.

## Testing results

**52 tests passed** in the recorded local run on 19 December 2026. The Maven build and Vite production build both succeeded.

| Suite | Coverage | Passed |
| --- | --- | ---: |
| Backend | Workflow integration (17), priority scoring (3), SLA policy (2), authentication and application startup (7) | 29 |
| Frontend | Routing (3), notifications (2), workflow actions (3), analytics (4), report data (4), duplicate checks (3), map risk (4) | 23 |
| **Total** | **0 failures** | **52** |

Run the suites and client build independently from the repository root.

```bash
(cd backend && mvn test -Dspring.profiles.active=test)
(cd frontend && npm test && npm run build)
```

The recorded count covers automated tests. For a manual end-to-end check, submit a complaint, assign it to a worker, upload repair evidence and confirm closure using the same tracking ID across all three portals.
