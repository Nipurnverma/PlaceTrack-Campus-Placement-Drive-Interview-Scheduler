
# PlaceTrack — Campus Placement Drive & Interview Scheduler

A full-stack project based on **PlaceTrack — Project Requirements, Explanation & UI Design Guide, PRD v1.0**. The implementation follows the PRD's six-screen layout and its Spring Boot 3 + React + MySQL architecture.

## Implemented scope

- Spring Boot 3 / Java 17 REST API, Spring Data JPA, Hibernate, validation, WebSocket/STOMP, OpenAPI/Swagger.
- React 18 + Vite UI with the PRD's orange `#F47B20`, navy `#1E293B`, slate `#F1F5F9` palette, six primary screens, responsive layouts, Recharts, toasts, and Active User Switcher.
- MySQL data model for users, student profiles, companies, drives, rounds, eligibility rules, applications, manual overrides, round results, panel availability, interview slots, and audit events.
- Rule-based eligibility with failed-rule explanations; offer policy; unique application protection; eligibility snapshots.
- Draft score uploads through CSV, cutoff calculations, and explicit publication of results.
- Greedy interview scheduling with overlap checks for students and panelists, including appointments across different drives.
- CSV/XLSX reports, sample seed data, Docker Compose, API documentation, and unit tests for core rule/offer policy behaviour.

## Important PRD scope decision

This PRD version is a **demo-mode application without login/register, JWT, Spring Security, or role-based endpoint security**. Users switch between the seeded Student, Recruiter, and Placement Officer personas from the top bar. The frontend sends the active user's ID in the `X-User-Id` request header. This is suitable for a local classroom/demo environment, not a public internet deployment without adding a proper security layer.

## Fastest setup — Docker Compose

Prerequisites: Docker Desktop with Docker Compose enabled.

1. Open a terminal in the project root (`PlaceTrack`).
2. Copy `.env.example` to `.env` and change `DB_PASSWORD` from the sample value.
3. Run:

   ```bash
   docker compose up --build
   ```

4. Open the app at **http://localhost:5173**.
5. Backend API: **http://localhost:8080/api**.
6. Swagger UI: **http://localhost:8080/swagger-ui.html**.
7. WebSocket/STOMP endpoint: **ws://localhost:8080/ws**.

The first startup creates the MySQL schema and inserts six companies, two recruiters, one placement officer, forty students, six sample drives, application examples, and sample panel availability. The data seeder runs only when the `users` table is empty. MySQL data persists in the `placetrack_mysql` Docker volume.

To stop the stack:

```bash
docker compose down
```

To reset all demo data (this deletes the local database volume):

```bash
docker compose down -v
docker compose up --build
```

## Local development without Docker

### 1. Database

Create a MySQL 8 database:

```sql
CREATE DATABASE placetrack_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

### 2. Backend

Requirements: JDK 17 and Maven 3.9+.

Set environment variables if your MySQL credentials differ from the defaults:

```text
DB_HOST=localhost
DB_PORT=3306
DB_NAME=placetrack_db
DB_USERNAME=root
DB_PASSWORD=your-password
DDL_AUTO=update
CORS_ALLOWED_ORIGINS=http://localhost:5173
```

Then:

```bash
cd backend
mvn spring-boot:run
```

### 3. Frontend

Requirements: Node.js 20+ and npm.

```bash
cd frontend
npm install
npm run dev
```

Open **http://localhost:5173**. The development environment file points the React app to `http://localhost:8080/api` and `ws://localhost:8080/ws`.

## Demo personas

There is no password in this PRD version. Use the Active User Switcher in the top-right corner:

| Persona | Name | Demo email |
|---|---|---|
| Placement Officer | Dr. Mehta | `officer@placetrack.local` |
| Recruiter | Rohit Sharma | `rohit@placetrack.local` |
| Recruiter | Priya Nair | `priya@placetrack.local` |
| Students | 40 sample students | `student01@placetrack.local` through `student40@placetrack.local` |

The switcher loads real user IDs from `GET /api/users`; do not assume a fixed ID after importing or changing database records.

## Main screens and routes

| Screen / workflow | Frontend route |
|---|---|
| Student dashboard | `/dashboard` |
| Drives and eligibility | `/drives` |
| Create drive and eligibility preview | `/drives/new` |
| Recruiter Kanban pipeline | `/drives/{driveId}/pipeline` |
| Interview scheduler | `/drives/{driveId}/schedule` |
| Officer approvals and student CSV import | `/approvals` |
| Placement analytics | `/reports` |
| Student applications | `/applications` |
| Student interviews | `/interviews` |
| Student profile | `/profile` |
| Audit activity | `/activity` |

## REST API summary

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/api/users` | Persona switcher data |
| GET / PUT | `/api/students/{id}` | Student profile |
| POST | `/api/students/import` | Bulk CSV student import |
| GET / POST | `/api/companies` | Company listing and creation |
| GET / POST | `/api/drives` | Drive listing and creation |
| POST | `/api/drives/eligibility-preview` | Preview eligibility before saving |
| PUT | `/api/drives/{id}/approve` | Officer approval/rejection |
| GET | `/api/drives/{id}/eligibility` | Candidate-by-candidate eligibility |
| POST | `/api/drives/{id}/overrides` | Manual override with note |
| POST / GET | `/api/applications` | Apply and filter applications |
| PUT | `/api/applications/{id}/move` | Update pipeline stage |
| PUT | `/api/applications/{id}/withdraw` | Withdraw before first round starts |
| POST | `/api/drives/{id}/scores` | Upload round score CSV and cutoff |
| POST | `/api/drives/{id}/results/publish` | Publish draft results |
| POST | `/api/rounds/{id}/availability` | Add panelist availability |
| POST | `/api/rounds/{id}/schedule` | Greedy auto-scheduler |
| GET / PUT | `/api/slots`, `/api/slots/{id}` | List and reschedule interview slots |
| PUT | `/api/slots/{id}/feedback` | Record interview score and feedback |
| GET | `/api/reports/summary` | Analytics data |
| GET | `/api/reports/export?format=csv\|xlsx` | Export reports |
| GET | `/api/activity` | Recent audit events |

Full API description is available in Swagger UI.

## CSV formats

### Student import

Use `samples/students-template.csv`. Required headers are `rollNo,fullName,email,branch,cgpa,activeBacklogs,graduationYear`; `skills` is optional. Put multiple skills in one quoted comma-separated cell. Invalid rows are reported with row numbers.

### Round scores

Use `samples/scores-template.csv`. Required header: `score` and either `email` or `rollNo`. Scores must be 0–100. The score upload saves **draft** decisions. It does not tell students anything until a recruiter explicitly publishes results.

## Business rules preserved from the PRD

- Every required eligibility rule must pass. Exclusions return readable reasons.
- A placed student may apply only to a DREAM drive or a drive paying at least `1.5 ×` the current offer.
- An application is unique for a `(drive_id, student_id)` pair; the database also has a unique constraint.
- The eligibility snapshot is stored when the student applies; later profile edits do not change that snapshot.
- A student or panelist cannot have overlapping interview slots. Back-to-back slots are allowed using `start < otherEnd && otherStart < end`.
- Draft round results are excluded from student-facing views and are only pushed after publication.
- WebSocket messages contain DTO-style event data, never JPA entities.

## Tests

Backend unit tests cover CGPA/branch/backlog evaluators and the placed-student offer policy:

```bash
cd backend
mvn test
```

The project also includes the PRD's core acceptance scenarios as a manual verification checklist in `docs/ACCEPTANCE.md`.

## Notes and limitations

- `ddl-auto=update` is configured for development as requested in the PRD. For production, use versioned database migrations and restricted database credentials.
- The included in-memory STOMP broker is intended for a single backend instance/demo. A multi-instance deployment needs a shared broker and externalized event delivery.
- Static source checks were performed: all frontend JS/JSX modules and backend Java files passed syntax parsing, and frontend relative imports were checked. This environment did not have Maven or Docker installed and could not resolve external package hosts, so a Maven dependency compile, JUnit execution, Docker build, and live MySQL/browser acceptance run were **not** performed. Run the commands above on a machine with the stated prerequisites; treat the runtime acceptance checklist as pending until those commands and workflows pass.
=======
# PlaceTrack – Campus Placement Drive & Interview Scheduler

PlaceTrack is a full-stack web application designed to simplify and streamline campus placement activities. It provides a centralized platform for managing placement drives, tracking student applications, checking eligibility, scheduling interviews, and monitoring placement progress.

The application aims to make campus placement management more organized, transparent, and efficient for students and placement coordinators.

## 🚀 Key Features

### 1. Placement Drive Management
- Create and manage campus placement drives.
- Maintain company and job-related information.
- Configure eligibility criteria for different placement opportunities.
- Track placement drive details and application deadlines.

### 2. Student Eligibility Management
- Evaluate student eligibility based on configurable criteria.
- Apply eligibility rules to placement opportunities.
- Identify eligible students for specific drives.

### 3. Application Lifecycle Management
- Track student applications throughout the recruitment process.
- Manage different recruitment stages.
- Visualize application progress using a Kanban-style pipeline.
- Maintain unpublished draft placement results.

### 4. Interview Scheduling
- Schedule interviews for eligible candidates.
- Manage interview schedules and availability.
- Detect scheduling conflicts.
- Organize interview rounds efficiently.

### 5. Real-Time Communication
- Real-time updates using WebSocket communication.
- STOMP-based messaging support.
- Keep application and scheduling information synchronized.

### 6. Reports & Analytics
- Visualize placement-related statistics.
- Generate reports for placement activities.
- Export placement data in CSV and Excel formats.
- Use charts to understand recruitment progress.

## 🛠️ Technology Stack

| Layer | Technologies |
|---|---|
| Frontend | React 18, Vite |
| Styling | Tailwind CSS |
| Backend | Java 17, Spring Boot 3 |
| Build Tool | Maven |
| Database | MySQL 8 |
| ORM | Spring Data JPA, Hibernate |
| Real-Time Communication | WebSocket, STOMP |
| Charts | Recharts |
| Deployment Architecture | Docker, Docker Compose, Nginx |

## 🏗️ Project Architecture

PlaceTrack follows a client-server architecture.

```text
              USER
                |
                v
       React Frontend
        (React + Vite)
                |
                v
        REST API Requests
                |
                v
       Spring Boot Backend
                |
       +--------+---------+
       |        |         |
       v        v         v
    Service  Repository  WebSocket
     Layer     Layer       |
       |        |          |
       v        v          v
       MySQL Database   Real-Time
                        Updates
```

### Backend Architecture

The backend follows a layered architecture:

- **Controller Layer:** Handles incoming HTTP requests and API responses.
- **Service Layer:** Contains business logic and application rules.
- **Repository Layer:** Communicates with the MySQL database using Spring Data JPA.
- **Entity Layer:** Represents database tables and their relationships.
- **DTO Layer:** Transfers structured data between the frontend and backend.

## 📂 Project Structure

### Backend

```text
backend/
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── com/example/placetrack/
│   │   │       ├── controller/
│   │   │       ├── service/
│   │   │       ├── repository/
│   │   │       ├── entity/
│   │   │       ├── dto/
│   │   │       ├── config/
│   │   │       └── PlaceTrackApplication.java
│   │   └── resources/
│   │       └── application.properties
│   └── test/
└── pom.xml
```

### Frontend

```text
frontend/
├── src/
│   ├── components/
│   ├── pages/
│   ├── services/
│   ├── hooks/
│   ├── assets/
│   ├── App.jsx
│   └── main.jsx
├── public/
└── package.json
```

*Note: The directory structure above represents the intended organization. Adjust folder names to match your actual repository.*

## ⚙️ Installation & Setup

### Prerequisites

Make sure you have the following installed:

- Java 17 or higher
- Node.js and npm
- MySQL 8
- Maven
- Git

### 1. Clone the Repository

```bash
git clone YOUR_REPOSITORY_URL
cd PlaceTrack
```

### 2. Backend Setup

Navigate to the backend directory:

```bash
cd backend
```

Configure your MySQL database in `application.properties`:

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/placetrack
spring.datasource.username=YOUR_DB_USERNAME
spring.datasource.password=YOUR_DB_PASSWORD

spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true

server.port=8080
```

Create the database:

```sql
CREATE DATABASE placetrack;
```

Run the Spring Boot application:

```bash
mvn spring-boot:run
```

The backend will start at:

```text
http://localhost:8080
```

### 3. Frontend Setup

Open another terminal and navigate to the frontend directory:

```bash
cd frontend
```

Install dependencies:

```bash
npm install
```

Start the development server:

```bash
npm run dev
```

The frontend will be available at the URL displayed by Vite, usually:

```text
http://localhost:5173
```

## 🔄 Application Workflow

1. Placement coordinators manage placement drives.
2. Eligibility rules determine which students can apply.
3. Applications move through different recruitment stages.
4. Interview schedules are created and checked for conflicts.
5. Real-time communication keeps relevant information updated.
6. Reports and analytics provide insights into placement activities.

## 🔐 User Context

The current application design uses an Active User Switcher and an `X-User-Id` request header for user context rather than a traditional JWT-based authentication system.

This is intended for the application's current user-context workflow and should not be treated as production-grade authentication.

## 🎯 Project Objectives

- Simplify campus placement administration.
- Reduce manual placement coordination.
- Automate student eligibility evaluation.
- Improve interview scheduling.
- Provide better visibility into recruitment progress.
- Generate meaningful placement analytics.

## 🔮 Future Enhancements

- Secure authentication and role-based access control.
- Student and recruiter dashboards.
- Email and notification integration.
- Advanced placement analytics.
- Enhanced reporting and export capabilities.
- Cloud deployment and scalability improvements.

## 👨‍💻 Developer

**Nipurn Verma**

Backend Developer | Java | Spring Boot | React | MySQL


---

⭐ If you find this project interesting, consider giving the repository a star!
