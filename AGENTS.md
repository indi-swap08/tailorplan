```markdown
# AGENT.md

## Project Overview
`tailorplan` is a full-stack monorepo for a PMBOK® 8th Edition–aligned IT project management tool focused on Initiating and Planning living documentation.

## Repository Structure
- `backend/`: Spring Boot 4.x application (`com.be.tailorplan`)
  - `domain/`: `Project`, `ProjectArtifact`, `ArtifactDocument`, `ProjectHistoryEntry`
  - `enums/`: `DevelopmentApproach`, `FocusArea`, `PerformanceDomain`, `ArtifactType`, `ArtifactStatus`, `DocumentSourceType`, `HistoryEntryType`
  - `repository/`: `ProjectRepository`, `ProjectArtifactRepository`, `ArtifactDocumentRepository`, `ProjectHistoryRepository`
  - `service/`: `ProjectService`, `TailoringService`, `ArtifactDocumentService`, `HistoryService`
  - `api/`: `HealthController`, `ProjectController`, `ArtifactController`, `ArtifactDocumentController`, `HistoryController`
  - `config/`: `CorsConfig` (allows `http://localhost:4200` on `/api/v1/**`)
- `frontend/`: Angular standalone application
  - `src/environments/environment.ts`: `apiBaseUrl: 'http://localhost:8080/api/v1'`
  - `src/app/core/models/`: `project.model.ts`, `artifact.model.ts`, `artifact-document.model.ts`, `history.model.ts`
  - `src/app/core/services/`: `project.service.ts`, `artifact.service.ts`, `artifact-document.service.ts`, `history.service.ts`
  - `src/app/features/projects/`: `projects-page.component.*` (separate `.ts`, `.html`, `.css`)
  - `src/app/features/workspace/`: `artifact-checklist.component.*`, `artifact-documents.component.*`, `project-history.component.*` (separate `.ts`, `.html`, `.css`)
  - `src/app/shared/`: `pipes/enum-label.pipe.ts`, `document-templates.ts`

## Coding Conventions & Constraints
- **Backend:**
  - Base package is `com.be.tailorplan`. All `@Entity`, `@Repository`, `@Service`, and `@RestController` classes must reside under this package.
  - Database is currently H2 in-memory (`jdbc:h2:mem:tailorplandb;DB_CLOSE_DELAY=-1`).
  - Preserve existing `status`, `tailoringNotes`, `content` and attached `ArtifactDocument`s whenever `TailoringService` re-tailors artifacts on approach changes.
  - Record a `ProjectHistoryEntry` (via `HistoryService`) whenever a project, artifact or document changes.
- **Frontend:**
  - Use Angular standalone components with separate `.ts`, `.html`, and `.css` files (avoid inline templates/styles).
  - Use `zone.js` (imported in `src/main.ts` and configured in `angular.json` polyfills) and `provideHttpClient()` in `app.config.ts`.
  - Use Angular `@if` / `@for` control flow syntax.