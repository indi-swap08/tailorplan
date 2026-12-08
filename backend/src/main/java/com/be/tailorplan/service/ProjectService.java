package com.be.tailorplan.service;

import com.be.tailorplan.domain.Project;
import com.be.tailorplan.domain.ProjectArtifact;
import com.be.tailorplan.enums.ArtifactStatus;
import com.be.tailorplan.enums.ArtifactType;
import com.be.tailorplan.enums.DevelopmentApproach;
import com.be.tailorplan.enums.FocusArea;
import com.be.tailorplan.enums.HistoryEntryType;
import com.be.tailorplan.enums.PerformanceDomain;
import com.be.tailorplan.repository.ProjectArtifactRepository;
import com.be.tailorplan.repository.ProjectRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Objects;

@Service
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final ProjectArtifactRepository artifactRepository;
    private final TailoringService tailoringService;
    private final HistoryService historyService;

    public ProjectService(
            ProjectRepository projectRepository,
            ProjectArtifactRepository artifactRepository,
            TailoringService tailoringService,
            HistoryService historyService
    ) {
        this.projectRepository = projectRepository;
        this.artifactRepository = artifactRepository;
        this.tailoringService = tailoringService;
        this.historyService = historyService;
    }

    public List<Project> findAll() {
        return projectRepository.findAll();
    }

    @Transactional
    public Project createWithTailoredArtifacts(Project project) {
        Project saved = projectRepository.save(project);
        List<ProjectArtifact> artifacts = tailoringService.generateInitialArtifacts(saved);
        artifactRepository.saveAll(artifacts);
        long required = artifacts.stream().filter(ProjectArtifact::isRequiredByTailoring).count();
        historyService.record(
                saved,
                null,
                HistoryEntryType.PROJECT_CREATED,
                "Project " + saved.getCode() + " created with " + artifacts.size()
                        + " tailored artifacts (" + required + " required) for a "
                        + saved.getApproach() + " approach",
                null,
                String.valueOf(saved.getApproach())
        );
        return saved;
    }

    public List<ProjectArtifact> getArtifactsForProject(Long projectId) {
        return artifactRepository.findByProjectId(projectId);
    }

    @Transactional
    public ProjectArtifact addArtifact(
            Long projectId,
            FocusArea focusArea,
            PerformanceDomain performanceDomain,
            ArtifactType artifactType,
            String title,
            Boolean requiredByTailoring,
            ArtifactStatus status,
            String tailoringNotes
    ) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Project " + projectId + " not found"
                ));

        if (focusArea == null || performanceDomain == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "focusArea and performanceDomain are required"
            );
        }
        String trimmedTitle = title == null ? "" : title.trim();
        if (trimmedTitle.isEmpty() || trimmedTitle.length() > 150) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "title is required and must be at most 150 characters"
            );
        }

        ProjectArtifact artifact = new ProjectArtifact(
                project,
                focusArea,
                performanceDomain,
                artifactType != null ? artifactType : ArtifactType.CUSTOM,
                trimmedTitle,
                requiredByTailoring == null || requiredByTailoring
        );
        if (status != null) {
            artifact.setStatus(status);
        }
        if (tailoringNotes != null && !tailoringNotes.trim().isEmpty()) {
            artifact.setTailoringNotes(tailoringNotes.trim());
        }

        ProjectArtifact saved = artifactRepository.save(artifact);
        historyService.record(
                project,
                saved,
                HistoryEntryType.ARTIFACT_TAILORING_CHANGED,
                "Added artifact \"" + saved.getTitle() + "\" ("
                        + (saved.isRequiredByTailoring() ? "required" : "optional") + ")",
                null,
                saved.isRequiredByTailoring() ? "Required" : "Optional"
        );
        return saved;
    }

    @Transactional
    public ProjectArtifact updateArtifact(
            Long projectId,
            Long artifactId,
            ArtifactStatus status,
            Boolean requiredByTailoring,
            String tailoringNotes
    ) {
        return updateArtifact(projectId, artifactId, status, requiredByTailoring, tailoringNotes, null);
    }

    @Transactional
    public ProjectArtifact updateArtifact(
            Long projectId,
            Long artifactId,
            ArtifactStatus status,
            Boolean requiredByTailoring,
            String tailoringNotes,
            String content
    ) {
        ProjectArtifact artifact = artifactRepository
                .findByIdAndProjectId(artifactId, projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Artifact " + artifactId + " not found for project " + projectId
                ));

        Project project = artifact.getProject();

        if (status != null && status != artifact.getStatus()) {
            ArtifactStatus previous = artifact.getStatus();
            artifact.setStatus(status);
            historyService.record(
                    project,
                    artifact,
                    HistoryEntryType.ARTIFACT_STATUS_CHANGED,
                    "Status of \"" + artifact.getTitle() + "\" changed",
                    String.valueOf(previous),
                    String.valueOf(status)
            );
        }
        if (requiredByTailoring != null && requiredByTailoring != artifact.isRequiredByTailoring()) {
            artifact.setRequiredByTailoring(requiredByTailoring);
            historyService.record(
                    project,
                    artifact,
                    HistoryEntryType.ARTIFACT_TAILORING_CHANGED,
                    "\"" + artifact.getTitle() + "\" marked as "
                            + (requiredByTailoring ? "required" : "optional"),
                    requiredByTailoring ? "Optional" : "Required",
                    requiredByTailoring ? "Required" : "Optional"
            );
        }
        if (tailoringNotes != null) {
            String trimmed = tailoringNotes.trim();
            String next = trimmed.isEmpty() ? null : trimmed;
            String previous = artifact.getTailoringNotes();
            if (!Objects.equals(previous, next)) {
                artifact.setTailoringNotes(next);
                historyService.record(
                        project,
                        artifact,
                        HistoryEntryType.ARTIFACT_TAILORING_CHANGED,
                        next == null
                                ? "Tailoring notes of \"" + artifact.getTitle() + "\" cleared"
                                : "Tailoring notes of \"" + artifact.getTitle() + "\" updated",
                        previous,
                        next
                );
            }
        }
        if (content != null) {
            String next = content.isBlank() ? null : content;
            if (!Objects.equals(artifact.getContent(), next)) {
                artifact.setContent(next);
                historyService.record(
                        project,
                        artifact,
                        HistoryEntryType.ARTIFACT_CONTENT_UPDATED,
                        "Content of \"" + artifact.getTitle() + "\" updated",
                        null,
                        null
                );
            }
        }

        return artifactRepository.save(artifact);
    }

    @Transactional
    public Project updateApproachAndRetailor(Long projectId, DevelopmentApproach newApproach) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Project " + projectId + " not found"
                ));

        DevelopmentApproach previousApproach = project.getApproach();
        if (previousApproach == newApproach) {
            return project;
        }

        project.setApproach(newApproach);
        Project savedProject = projectRepository.save(project);
        historyService.record(
                savedProject,
                null,
                HistoryEntryType.APPROACH_CHANGED,
                "Development approach changed; artifact checklist re-tailored",
                String.valueOf(previousApproach),
                String.valueOf(newApproach)
        );

        List<ProjectArtifact> existing = artifactRepository.findByProjectId(projectId);
        List<ProjectArtifact> recalculated = tailoringService.generateInitialArtifacts(savedProject);

        recalculated.forEach(fresh ->
                existing.stream()
                        .filter(current -> current.getArtifactType() == fresh.getArtifactType())
                        .findFirst()
                        .ifPresent(current -> {
                            boolean wasRequired = current.isRequiredByTailoring();
                            current.setTitle(fresh.getTitle());
                            current.setRequiredByTailoring(fresh.isRequiredByTailoring());
                            if (wasRequired != current.isRequiredByTailoring()) {
                                historyService.record(
                                        savedProject,
                                        current,
                                        HistoryEntryType.ARTIFACT_TAILORING_CHANGED,
                                        "\"" + current.getTitle() + "\" re-tailored as "
                                                + (current.isRequiredByTailoring() ? "required" : "optional")
                                                + " for " + newApproach,
                                        wasRequired ? "Required" : "Optional",
                                        current.isRequiredByTailoring() ? "Required" : "Optional"
                                );
                            }
                        })
        );

        artifactRepository.saveAll(existing);
        return savedProject;
    }
}