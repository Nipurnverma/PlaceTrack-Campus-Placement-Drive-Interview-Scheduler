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
