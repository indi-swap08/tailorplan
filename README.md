# TailorPlan

**TailorPlan** is an IT project management workspace aligned with **PMBOK® 8th Edition** Initiating and Planning focus areas. It emphasizes **Living Documentation** through dynamic tailoring—automatically generating and adapting project artifact checklists based on the selected development approach (`PREDICTIVE`, `ADAPTIVE`, or `HYBRID`).

## Architecture & Tech Stack

Monorepo layout:
- `backend/` — Java Spring Boot 4.x REST API, Spring Data JPA, H2 in-memory database (initial), package `com.be.tailorplan`
- `frontend/` — Angular standalone application, Reactive Forms, `HttpClient`
- `docs/` — Project documentation

## Key Features

- **Project Management:** Create and list projects with sponsor, PM, and development approach metadata.
- **Dynamic Tailoring Engine (`TailoringService`):** Automatically generates Initiation and Planning artifacts categorized by `FocusArea` (`INITIATING`, `PLANNING`) and `PerformanceDomain` (`GOVERNANCE`, `SCOPE`, `SCHEDULE`, `FINANCE`, `STAKEHOLDERS`, `RESOURCES`, `RISK`).
- **Living Checklist:** Filter artifacts by focus area, performance domain, or required status; update lifecycle status (`NOT_STARTED`, `DRAFT`, `IN_REVIEW`, `APPROVED`), toggle `requiredByTailoring`, and save `tailoringNotes` rationale.
- **Approach Re-Tailoring:** Switch a project's `DevelopmentApproach` at any time to recalculate artifact requirements and titles while preserving existing statuses and notes.

## Getting Started

### Prerequisites
- Java 21+ & Maven (or `./mvnw`)
- Node.js & Angular CLI (`ng`)

### 1. Start the Backend (`http://localhost:8080`)
API Endpoints
GET /api/v1/health — Service health check

GET /api/v1/projects — List all projects

POST /api/v1/projects — Create a project and auto-generate tailored artifacts

PATCH /api/v1/projects/{projectId}/approach — Update development approach and re-tailor artifacts

GET /api/v1/projects/{projectId}/artifacts — List artifacts for a project

PATCH /api/v1/projects/{projectId}/artifacts/{artifactId} — Update artifact status, requiredByTailoring, or tailoringNotes

```bash
cd backend
./mvnw spring-boot:run

