package com.be.tailorplan.service;

import com.be.tailorplan.domain.ArtifactDocument;
import com.be.tailorplan.domain.Project;
import com.be.tailorplan.domain.ProjectArtifact;
import com.be.tailorplan.domain.ProjectHistoryEntry;
import com.be.tailorplan.enums.ArtifactStatus;
import com.be.tailorplan.enums.DevelopmentApproach;
import com.be.tailorplan.enums.DocumentSourceType;
import com.be.tailorplan.enums.HistoryEntryType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class HistoryAndDocumentServiceTests {

    @Autowired
    private ProjectService projectService;

    @Autowired
    private HistoryService historyService;

    @Autowired
    private ArtifactDocumentService documentService;

    private Project newProject(String code) {
        return projectService.createWithTailoredArtifacts(
                new Project(code, "Test " + code, "Sponsor", "Pat PM", DevelopmentApproach.PREDICTIVE)
        );
    }

    private ProjectArtifact firstArtifact(Project project) {
        return projectService.getArtifactsForProject(project.getId()).getFirst();
    }

    @Test
    void recordsProjectCreationAndArtifactChanges() {
        Project project = newProject("HIST-1");
        ProjectArtifact artifact = firstArtifact(project);

        projectService.updateArtifact(project.getId(), artifact.getId(), ArtifactStatus.DRAFT, null, null, null);
        projectService.updateArtifact(project.getId(), artifact.getId(), null, null, "  why  ", null);
        projectService.updateArtifact(project.getId(), artifact.getId(), null, null, null, "# Charter");
        // Unchanged values must not create noise entries.
        projectService.updateArtifact(project.getId(), artifact.getId(), ArtifactStatus.DRAFT, null, "why", null);

        List<ProjectHistoryEntry> history = historyService.getHistory(project.getId(), null, null);
        assertEquals(4, history.size());
        assertEquals(HistoryEntryType.ARTIFACT_CONTENT_UPDATED, history.get(0).getEntryType());
        assertEquals(HistoryEntryType.ARTIFACT_TAILORING_CHANGED, history.get(1).getEntryType());
        assertEquals("why", history.get(1).getNewValue());
        ProjectHistoryEntry statusEntry = history.get(2);
        assertEquals(HistoryEntryType.ARTIFACT_STATUS_CHANGED, statusEntry.getEntryType());
        assertEquals("NOT_STARTED", statusEntry.getPreviousValue());
        assertEquals("DRAFT", statusEntry.getNewValue());
        assertEquals(artifact.getId(), statusEntry.getArtifactId());
        assertEquals(artifact.getTitle(), statusEntry.getArtifactTitle());
        assertEquals("Pat PM", statusEntry.getActorName());
        assertEquals(HistoryEntryType.PROJECT_CREATED, history.get(3).getEntryType());
        assertNotNull(history.get(3).getCreatedAt());

        List<ProjectHistoryEntry> statusOnly = historyService.getHistory(
                project.getId(), HistoryEntryType.ARTIFACT_STATUS_CHANGED, null);
        assertEquals(1, statusOnly.size());
    }

    @Test
    void recordsApproachChangeAndPreservesProgress() {
        Project project = newProject("HIST-2");
        ProjectArtifact artifact = firstArtifact(project);
        projectService.updateArtifact(project.getId(), artifact.getId(), ArtifactStatus.APPROVED, null, "keep", "body");
        documentService.create(project.getId(), artifact.getId(), "Draft", "text");

        projectService.updateApproachAndRetailor(project.getId(), DevelopmentApproach.ADAPTIVE);

        ProjectArtifact after = projectService.getArtifactsForProject(project.getId()).stream()
                .filter(a -> a.getId().equals(artifact.getId()))
                .findFirst()
                .orElseThrow();
        assertEquals(ArtifactStatus.APPROVED, after.getStatus());
        assertEquals("keep", after.getTailoringNotes());
        assertEquals("body", after.getContent());
        assertEquals(1, documentService.list(project.getId(), artifact.getId()).size());

        List<ProjectHistoryEntry> approach = historyService.getHistory(
                project.getId(), HistoryEntryType.APPROACH_CHANGED, null);
        assertEquals(1, approach.size());
        assertEquals("PREDICTIVE", approach.getFirst().getPreviousValue());
        assertEquals("ADAPTIVE", approach.getFirst().getNewValue());
    }

    @Test
    void addsCommentsWithOptionalArtifactScope() {
        Project project = newProject("HIST-3");
        ProjectArtifact artifact = firstArtifact(project);

        ProjectHistoryEntry general = historyService.addComment(project.getId(), null, null, "  Kickoff done ");
        assertEquals(HistoryEntryType.COMMENT, general.getEntryType());
        assertEquals("Kickoff done", general.getSummary());
        assertEquals("Pat PM", general.getActorName());
        assertNull(general.getArtifactId());

        ProjectHistoryEntry scoped = historyService.addComment(project.getId(), "Alex", artifact.getId(), "Review it");
        assertEquals("Alex", scoped.getActorName());
        assertEquals(artifact.getId(), scoped.getArtifactId());

        assertEquals(1, historyService.getHistory(project.getId(), HistoryEntryType.COMMENT, artifact.getId()).size());
        assertThrows(ResponseStatusException.class,
                () -> historyService.addComment(project.getId(), null, null, "   "));
        assertThrows(ResponseStatusException.class,
                () -> historyService.addComment(project.getId(), null, 999_999L, "x"));
        assertThrows(ResponseStatusException.class,
                () -> historyService.getHistory(999_999L, null, null));
    }

    @Test
    void managesLinkUploadAndCreatedDocuments() {
        Project project = newProject("DOC-1");
        ProjectArtifact artifact = firstArtifact(project);
        Long pid = project.getId();
        Long aid = artifact.getId();

        ArtifactDocument link = documentService.addLink(pid, aid, "Charter (Drive)",
                "https://drive.google.com/file/d/abc/view");
        assertEquals(DocumentSourceType.DRIVE_LINK, link.getSourceType());
        assertThrows(ResponseStatusException.class,
                () -> documentService.addLink(pid, aid, "Bad", "not a url"));
        assertThrows(ResponseStatusException.class,
                () -> documentService.addLink(pid, aid, "Bad", "ftp://example.com/file"));

        byte[] bytes = "hello".getBytes(StandardCharsets.UTF_8);
        ArtifactDocument uploaded = documentService.upload(pid, aid, null,
                new MockMultipartFile("file", "charter.pdf", "application/pdf", bytes));
        assertEquals(DocumentSourceType.UPLOADED, uploaded.getSourceType());
        assertEquals("charter.pdf", uploaded.getTitle());
        assertEquals(5L, uploaded.getFileSize());
        assertArrayEquals(bytes, documentService.get(pid, aid, uploaded.getId()).getData());
        assertThrows(ResponseStatusException.class, () -> documentService.upload(pid, aid, null,
                new MockMultipartFile("file", "empty.txt", "text/plain", new byte[0])));

        ArtifactDocument created = documentService.create(pid, aid, "Living charter", "## Purpose");
        ArtifactDocument edited = documentService.update(pid, aid, created.getId(), "Living charter v2", "## Goals");
        assertEquals("Living charter v2", edited.getTitle());
        assertEquals("## Goals", edited.getContent());
        assertThrows(ResponseStatusException.class,
                () -> documentService.update(pid, aid, link.getId(), null, "content"));

        assertEquals(3, documentService.list(pid, aid).size());
        documentService.delete(pid, aid, uploaded.getId());
        assertEquals(2, documentService.list(pid, aid).size());
        assertThrows(ResponseStatusException.class, () -> documentService.get(pid, aid, uploaded.getId()));

        assertEquals(3, historyService.getHistory(pid, HistoryEntryType.DOCUMENT_ADDED, aid).size());
        assertEquals(1, historyService.getHistory(pid, HistoryEntryType.DOCUMENT_REMOVED, aid).size());
        assertEquals(1, historyService.getHistory(pid, HistoryEntryType.ARTIFACT_CONTENT_UPDATED, aid).size());
    }
}
