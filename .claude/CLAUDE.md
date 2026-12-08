# CLAUDE.md

This file provides guidance to Claude Code when working with code in this repository.

## Project Context
`tailorplan` is a monorepo with a Spring Boot 4.x backend (`../backend`) and an Angular standalone frontend (`frontend/`). It implements PMBOK® 8th Edition Initiating and Planning artifact tailoring based on `DevelopmentApproach` (`PREDICTIVE`, `ADAPTIVE`, `HYBRID`).

## Common Commands

### Backend (`../backend`)
- Run dev server: `./mvnw spring-boot:run`
- Run tests: `./mvnw test`

### Frontend (`../frontend`)
- Run dev server: `ng serve` (runs on `http://localhost:4200`)
- Build: `ng build`

## Architecture Notes
- **REST API:** All endpoints are prefixed with `/api/v1`. CORS is configured in `com.be.tailorplan.config.CorsConfig` for `http://localhost:4200`.
- **Data Model:**
  - `Project` (`id`, `code`, `name`, `sponsorName`, `pmName`, `approach`)
  - `ProjectArtifact` (`id`, `project`, `focusArea`, `performanceDomain`, `artifactType`, `title`, `requiredByTailoring`, `status`, `tailoringNotes`)
- **Tailoring Logic:** `TailoringService.generateInitialArtifacts(Project)` determines default `requiredByTailoring` flags and approach-specific titles. `ProjectService.updateApproachAndRetailor` updates those fields on approach change without overwriting `status` or `tailoringNotes`.
- **Frontend State:** `ProjectsPageComponent` manages project creation/selection and passes `selectedProject` to `ArtifactChecklistComponent`, which handles filtering and `PATCH` updates for status, tailoring toggles, and rationale notes.