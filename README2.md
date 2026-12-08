# TailorPlan

**TailorPlan** is an IT project management workspace aligned with **PMBOK® 8th Edition** Initiating and Planning focus areas. It focuses on **Living Documentation**—dynamically generating and adapting project artifact checklists across the seven Project Performance Domains (`GOVERNANCE`, `SCOPE`, `SCHEDULE`, `FINANCE`, `STAKEHOLDERS`, `RESOURCES`, `RISK`) based on a project's `DevelopmentApproach` (`PREDICTIVE`, `ADAPTIVE`, or `HYBRID`).

## Architecture & Tech Stack

Monorepo structure:
- `backend/` — Java Spring Boot 4.x REST API, Spring Data JPA, H2 / PostgreSQL, package `com.be.tailorplan`
- `frontend/` — Angular standalone application, Reactive Forms, `HttpClient`, `zone.js`
- `docs/` — Project documentation and architecture notes

## Core & Planned Capabilities

### Current / Core Scope
- **Project Lifecycle & Approach Tailoring:** Create and manage projects (`PREDICTIVE`, `ADAPTIVE`, `HYBRID`) and dynamically generate tailored `INITIATING` and `PLANNING` artifacts via `TailoringService`.
- **Living Artifact Checklist:** Filter by focus area, performance domain, or tailoring requirement; update artifact status (`NOT_STARTED`, `DRAFT`, `IN_REVIEW`, `APPROVED`), toggle `requiredByTailoring`, record `tailoringNotes`, and edit living artifact `content`.
- **Runtime Approach Re-Tailoring:** Switch `DevelopmentApproach` while recalculating titles and tailoring requirements and preserving existing statuses, notes, content, attached documents, and history.
- **Artifact Documentation (`ArtifactDocument`):** Link external/Google Drive URLs, upload files, and create/edit in-app living documents per artifact.
- **Change & Comment History (`ProjectHistoryEntry`):** Track automatic change events and manual team comments across the project and individual artifacts.

### High-Value Enterprise IT PM Additions (Roadmap)
- **Governance & Approval Gates:** Formal sign-off/approval tracking, tailoring waiver rationale, and readiness checks across domains.
- **Baseline Snapshots:** Point-in-time planning baseline captures to compare scope, tailoring, and content drift over time.
- **Change Requests & Cross-Domain Traceability:** Log scope/change requests and link assumptions, risks, and dependencies to affected artifacts.
- **Ownership, Stakeholders & Readiness Rollups:** Assign artifact owners/due dates, track stakeholder engagement, view domain completion rollups, and export audit/steering packs.

## Getting Started

### Prerequisites
- Java 21+ and Maven (`./mvnw`)
- Node.js and Angular CLI (`ng`)

### 1. Run Backend (`http://localhost:8080`)
```bash
cd backend
./mvnw spring-boot:run