# TailorPlan — Junie Project Guidelines & Feature Specification

## 1. Project Overview
**TailorPlan** is a PMBOK® 8th Edition–aligned IT project management workspace focused on **Initiating and Planning "Living Documentation."**
Instead of static templates, TailorPlan dynamically tailors a project's artifact checklist based on its `DevelopmentApproach` (`PREDICTIVE`, `ADAPTIVE`, `HYBRID`) across the seven Project Performance Domains (`GOVERNANCE`, `SCOPE`, `SCHEDULE`, `FINANCE`, `STAKEHOLDERS`, `RESOURCES`, `RISK`).

## 2. Tech Stack & Monorepo Structure
- `../backend`: Java 21+, Spring Boot 4.x, Spring Data JPA, H2 (or PostgreSQL), Maven (`./mvnw`).
  - Base package: `com.be.tailorplan`
  - `domain/`: `Project`, `ProjectArtifact`, `ArtifactDocument`, `ProjectHistoryEntry`, and enums (`DevelopmentApproach`, `FocusArea`, `PerformanceDomain`, `ArtifactType`, `ArtifactStatus`, `DocumentSourceType`, `HistoryEntryType`)
  - `repository/`: `ProjectRepository`, `ProjectArtifactRepository`, `ArtifactDocumentRepository`, `ProjectHistoryRepository`
  - `service/`: `ProjectService`, `TailoringService`, `ArtifactDocumentService`, `HistoryService`
  - `web/`: `HealthController`, `ProjectController`, `ArtifactController`, `ArtifactDocumentController`, `HistoryController`
  - `config/`: `CorsConfig` (allows `http://localhost:4200` on `/api/v1/**`)
- `../frontend`: Angular (standalone components), Reactive Forms, `HttpClient`, `zone.js`.
  - `src/environments/environment.ts`: `apiBaseUrl: 'http://localhost:8080/api/v1'`
  - `src/app/core/models/`: `project.model.ts`, `artifact.model.ts`, `artifact-document.model.ts`, `history.model.ts`
  - `src/app/core/services/`: `project.service.ts`, `artifact.service.ts`, `artifact-document.service.ts`, `history.service.ts`
  - `src/app/features/projects/`: `projects-page.component.*`
  - `src/app/features/workspace/`: `artifact-checklist.component.*`, `artifact-documents.component.*`, `project-history.component.*`

## 3. Existing Domain & APIs
- **Project** (`id`, `code`, `name`, `sponsorName`, `pmName`, `approach`)
- **ProjectArtifact** (`id`, `project`, `focusArea`, `performanceDomain`, `artifactType`, `title`, `requiredByTailoring`, `status`, `tailoringNotes`, `content`)
- **Implemented Endpoints (`/api/v1`)**:
  - `GET /health`
  - `GET /projects` & `POST /projects` (auto-generates tailored artifacts via `TailoringService`)
  - `PATCH /projects/{projectId}/approach` (re-tailors `title` and `requiredByTailoring` while preserving `status`, `tailoringNotes`, and `content`)
  - `GET /projects/{projectId}/artifacts`
  - `PATCH /projects/{projectId}/artifacts/{artifactId}` (updates `status`, `requiredByTailoring`, `tailoringNotes`, `content`)

---

## 4. Features to Implement

### 4.1 Project & Artifact Change + Comment History (`ProjectHistoryEntry`)
Track a chronological audit trail and comment log per project (optionally linked to a specific `ProjectArtifact`) so team members can see recent changes and leave notes/comments.

#### Backend Design (`com.be.tailorplan`)
Create `ProjectHistoryEntry` (`project_history_entries` table):
- `id` (`Long`)
- `project` (`Project`, `@ManyToOne(fetch = FetchType.LAZY, optional = false)`)
- `artifact` (`ProjectArtifact`, `@ManyToOne(fetch = FetchType.LAZY)`, nullable — set when the change or comment applies to a specific artifact)
- `entryType` (`enum HistoryEntryType`: `COMMENT`, `PROJECT_CREATED`, `APPROACH_CHANGED`, `ARTIFACT_STATUS_CHANGED`, `ARTIFACT_TAILORING_CHANGED`, `ARTIFACT_CONTENT_UPDATED`, `DOCUMENT_ADDED`, `DOCUMENT_REMOVED`)
- `actorName` (`String`, nullable — defaults to project `pmName` or `"System"` / `"PM"` when not supplied)
- `summary` (`String`, required — concise human-readable description of what changed or the comment text)
- `previousValue` (`String`, nullable — e.g., `HYBRID` or `DRAFT`)
- `newValue` (`String`, nullable — e.g., `ADAPTIVE` or `APPROVED`)
- `createdAt` (`Instant`, `@Column(nullable = false, updatable = false)`)

**Service & Hook Rules (`HistoryService`):**
- Record a `ProjectHistoryEntry` automatically whenever:
  - A project is created (`PROJECT_CREATED`)
  - A project's `DevelopmentApproach` changes (`APPROACH_CHANGED`, recording old vs. new approach)
  - An artifact's `status` changes (`ARTIFACT_STATUS_CHANGED`, recording old vs. new status)
  - An artifact's `requiredByTailoring` or `tailoringNotes` changes (`ARTIFACT_TAILORING_CHANGED`)
  - An artifact's `content` is saved (`ARTIFACT_CONTENT_UPDATED`)
  - A document is linked, uploaded, created, or deleted (`DOCUMENT_ADDED` / `DOCUMENT_REMOVED`)
- Allow users to post manual comments (`COMMENT`) on the project (and optionally scoped to an `artifactId`).

**New History Endpoints:**
- `GET /api/v1/projects/{projectId}/history` — Returns history entries ordered by `createdAt DESC` (optional query params: `entryType`, `artifactId`).
- `POST /api/v1/projects/{projectId}/comments` — Adds a `COMMENT` entry (`{ authorName?, artifactId?, comment }`).

#### Frontend Design (`../frontend/src/app`)
- Add `ProjectHistoryEntry`, `HistoryEntryType`, and `CreateCommentRequest` in `core/models/history.model.ts`.
- Add `HistoryService` in `core/services/history.service.ts` (`getHistory`, `addComment`).
- Create `ProjectHistoryComponent` (`features/workspace/project-history.*`) and render it on the selected project workspace:
  - **Add Comment Form:** Optional author name, optional artifact selector (for artifact-scoped comments), comment input, and **Post Comment** button.
  - **Activity & Comment Feed:** Chronological list showing `entryType` badge, timestamp, optional artifact title, actor, summary/comment, and `previousValue -> newValue` diffs when present.
  - Refresh history automatically after creating a project, switching approach, updating an artifact, modifying documents, or posting a comment.

---

### 4.2 Artifact Document Management (`ArtifactDocument`)
Each `ProjectArtifact` should support three ways to attach or author living documentation:
1. **Link Google Drive / External URLs**
2. **Upload Files** (PDF, DOCX, XLSX, PNG, etc.)
3. **Create Living Documents** (in-app editor with default format or setup for resepective documents)

#### Backend Design (`com.be.tailorplan`)
Create `ArtifactDocument` (`artifact_documents` table) with `@ManyToOne` to `ProjectArtifact`:
- `id` (`Long`)
- `artifact` (`ProjectArtifact`, `@ManyToOne(fetch = FetchType.LAZY, optional = false)`)
- `sourceType` (`enum DocumentSourceType`: `CREATED`, `UPLOADED`, `DRIVE_LINK`)
- `title` (`String`, required)
- `externalUrl` (`String`, nullable — used when `sourceType == DRIVE_LINK`)
- `fileName` (`String`, nullable — used when `sourceType == UPLOADED`)
- `mimeType` (`String`, nullable)
- `fileSize` (`Long`, nullable)
- `storagePath` (`String`, nullable — e.g. `./uploads/{projectId}/{artifactId}/...`) or `@Lob byte[] data`
- `content` (`TEXT`, nullable — used when `sourceType == CREATED`)
- `createdAt`, `updatedAt` (`Instant`)

**New Document Endpoints (`/api/v1/projects/{projectId}/artifacts/{artifactId}/documents`):**
- `GET /` — List all documents/links attached to an artifact.
- `POST /link` — Save a Google Drive or external URL (`{ title, externalUrl }`). Validate URL format.
- `POST /upload` — `MultipartFile` upload (`multipart/form-data`), stores file and metadata.
- `POST /create` — Create a new in-app living document (`{ title, content }`).
- `GET /{docId}/download` — Download/stream an uploaded file with proper `Content-Type` and `Content-Disposition`.
- `PATCH /{docId}` — Update title or `content` of a `CREATED` document.
- `DELETE /{docId}` — Remove a document/link (and delete stored file if `UPLOADED`).

#### Frontend Design (`../frontend/src/app`)
- Add `ArtifactDocument` and `DocumentSourceType` in `core/models/artifact-document.model.ts`.
- Add `ArtifactDocumentService` in `core/services/artifact-document.service.ts`.
- In `ArtifactChecklistComponent` (or `ArtifactDocumentsComponent` inside `features/workspace/`):
  - Display attached documents/links per artifact with badges (`DRIVE_LINK`, `UPLOADED`, `CREATED`).
  - Provide controls per artifact to **Link Drive**, **Upload File**, or **Create Document** (with title + editor/content), plus view/download/delete actions.

---

## 5. Coding Rules & Guardrails for Junie
1. **Backend Package Rule:** All `@Entity`, `@Repository`, `@Service`, `@RestController`, and `@Configuration` classes MUST live under `com.be.tailorplan.*`.
2. **Preserve Tailoring Progress:** Never overwrite `status`, `tailoringNotes`, `content`, or attached `ArtifactDocument` records when `DevelopmentApproach` changes; always append a `ProjectHistoryEntry` when approach or artifacts change.
3. **Frontend Component Structure:** Always use Angular **standalone components** with **separate `.ts`, `.html`, and `.css` files**. Do not use inline `template` or `styles`.
4. **Angular Control Flow:** Use `@if`, `@for`, and `@else` instead of `*ngIf` / `*ngFor`.
5. **Zone.js:** Keep `import 'zone.js';` at the top of `src/main.ts` and `"zone.js"` in `angular.json` polyfills.
6. **CORS:** Keep `http://localhost:4200` allowed on `/api/v1/**` in `CorsConfig`.
7. **Verification:** After making changes, run `./mvnw test` in `../backend` and `ng build` in `frontend/` to confirm zero compile/type errors.