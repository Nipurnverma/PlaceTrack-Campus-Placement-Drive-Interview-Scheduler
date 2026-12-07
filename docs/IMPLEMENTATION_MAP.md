# PRD-to-code implementation map

This map points from the PlaceTrack PRD sections to the implementation entry points.

| PRD topic | Main implementation |
|---|---|
| Architecture and stack (section 4) | `backend/pom.xml`, `backend/src/main/resources/application.properties`, `frontend/package.json`, `docker-compose.yml` |
| Users, companies and student profiles (sections 5–6) | `model/entity/UserAccount.java`, `StudentProfile.java`, `Company.java`; `UserController`, `StudentController`, `CompanyController`; `StudentService`, `CompanyService`; `config/DataSeeder.java` |
| Drive/round/rule model | `model/entity/Drive.java`, `DriveRound.java`, `EligibilityRule.java`; `DriveService`; `DriveController` |
| Eligibility rules and explainable failures (section 7.1) | `eligibility/` evaluators; `EligibilityService`; `GET /api/drives/{id}/eligibility` and `POST /api/drives/eligibility-preview` |
| Applications and offer policy | `PlacementApplication.java`, `EligibilityOverride.java`, `ApplicationService`, `OfferPolicyService`; `ApplicationController` |
| Pipeline, score CSV and publication | `RoundResult.java`, `ApplicationService`; `frontend/src/pages/Pipeline.jsx` |
| Greedy scheduler and clash prevention (section 7.2) | `PanelAvailability.java`, `InterviewSlot.java`, `SchedulerService`, `InterviewSlotRepository`; `frontend/src/pages/Scheduler.jsx` |
| STOMP events | `config/WebSocketConfig.java`, `websocket/PlacementEventPublisher.java`, `frontend/src/hooks/useLiveEvents.js` |
| Activity/audit | `ActivityLog.java`, `AuditService`, `ActivityController`; `frontend/src/pages/ActivityLog.jsx` |
| Dashboard and six UI screens (section 8) | `frontend/src/pages/`, `frontend/src/components/layout/AppLayout.jsx`, `frontend/src/styles.css` |
| CSV/XLSX reports | `ReportsService`, `ReportController`; `frontend/src/pages/Reports.jsx` |
| API documentation (section 9) | `config/OpenApiConfig.java`; Swagger UI at `/swagger-ui.html` |
| Local deployment (section 10) | `docker-compose.yml`, `backend/Dockerfile`, `frontend/Dockerfile`, `deploy/nginx/default.conf`, `.env.example` |

## Demo identity model

This PRD intentionally has no authentication or role-based endpoint protection. The React Active User Switcher changes the persona and Axios sends the selected ID as `X-User-Id`. This is for a trusted local demonstration only.

## Result publication model

Recruiter pipeline moves and score imports are stored as `RoundResult` drafts. Recruiter endpoints and the Kanban view can inspect those drafts; student-facing application DTOs omit draft decisions/scores. `POST /api/drives/{id}/results/publish?roundId=...` applies the saved decisions and publishes notifications.
