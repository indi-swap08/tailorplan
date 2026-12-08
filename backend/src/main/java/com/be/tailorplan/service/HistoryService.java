package com.be.tailorplan.service;

import com.be.tailorplan.domain.Project;
import com.be.tailorplan.domain.ProjectArtifact;
import com.be.tailorplan.domain.ProjectHistoryEntry;
import com.be.tailorplan.enums.HistoryEntryType;
import com.be.tailorplan.repository.ProjectArtifactRepository;
import com.be.tailorplan.repository.ProjectHistoryRepository;
import com.be.tailorplan.repository.ProjectRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * Records and queries the chronological audit trail and comment log of a project.
 */
@Service
public class HistoryService {

    static final int COMMENT_MAX_LENGTH = 2000;
    static final int ACTOR_MAX_LENGTH = 120;
    private static final int VALUE_MAX_LENGTH = 500;

    private final ProjectHistoryRepository historyRepository;
    private final ProjectRepository projectRepository;
    private final ProjectArtifactRepository artifactRepository;

    public HistoryService(
            ProjectHistoryRepository historyRepository,
            ProjectRepository projectRepository,
            ProjectArtifactRepository artifactRepository
    ) {
        this.historyRepository = historyRepository;
        this.projectRepository = projectRepository;
        this.artifactRepository = artifactRepository;
    }

    /**
     * Appends an automatically generated entry. The actor defaults to the project's PM (or "System").
     */
    @Transactional
    public ProjectHistoryEntry record(
            Project project,
            ProjectArtifact artifact,
            HistoryEntryType entryType,
            String summary,
            String previousValue,
            String newValue
    ) {
        return historyRepository.save(new ProjectHistoryEntry(
                project,
                artifact,
                entryType,
                defaultActor(project),
                truncate(summary, COMMENT_MAX_LENGTH),
                truncate(previousValue, VALUE_MAX_LENGTH),
                truncate(newValue, VALUE_MAX_LENGTH)
        ));
    }

    @Transactional(readOnly = true)
    public List<ProjectHistoryEntry> getHistory(Long projectId, HistoryEntryType entryType, Long artifactId) {
        requireProject(projectId);
        return historyRepository.search(projectId, entryType, artifactId);
    }

    @Transactional
    public ProjectHistoryEntry addComment(Long projectId, String authorName, Long artifactId, String comment) {
        Project project = requireProject(projectId);

        String text = comment == null ? "" : comment.trim();
        if (text.isEmpty() || text.length() > COMMENT_MAX_LENGTH) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "comment is required and must be at most " + COMMENT_MAX_LENGTH + " characters"
            );
        }

        String author = authorName == null ? "" : authorName.trim();
        if (author.length() > ACTOR_MAX_LENGTH) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "authorName must be at most " + ACTOR_MAX_LENGTH + " characters"
            );
        }

        ProjectArtifact artifact = null;
        if (artifactId != null) {
            artifact = artifactRepository.findByIdAndProjectId(artifactId, projectId)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Artifact " + artifactId + " not found for project " + projectId
                    ));
        }

        return historyRepository.save(new ProjectHistoryEntry(
                project,
                artifact,
                HistoryEntryType.COMMENT,
                author.isEmpty() ? defaultActor(project) : author,
                text,
                null,
                null
        ));
    }

    private Project requireProject(Long projectId) {
        return projectRepository.findById(projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Project " + projectId + " not found"
                ));
    }

    private static String defaultActor(Project project) {
        String pm = project.getPmName();
        return pm == null || pm.isBlank() ? "System" : pm;
    }

    private static String truncate(String value, int max) {
        if (value == null || value.length() <= max) {
            return value;
        }
        return value.substring(0, max - 1) + "…";
    }
}
