package com.be.tailorplan.service;

import com.be.tailorplan.domain.Project;
import com.be.tailorplan.domain.ProjectArtifact;
import com.be.tailorplan.enums.ArtifactStatus;
import com.be.tailorplan.enums.ArtifactType;
import com.be.tailorplan.enums.DevelopmentApproach;
import com.be.tailorplan.enums.FocusArea;
import com.be.tailorplan.enums.PerformanceDomain;
import com.be.tailorplan.repository.ProjectArtifactRepository;
import com.be.tailorplan.repository.ProjectRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final ProjectArtifactRepository artifactRepository;
    private final TailoringService tailoringService;

    public ProjectService(
            ProjectRepository projectRepository,
            ProjectArtifactRepository artifactRepository,
            TailoringService tailoringService
    ) {
        this.projectRepository = projectRepository;
        this.artifactRepository = artifactRepository;
        this.tailoringService = tailoringService;
    }

    public List<Project> findAll() {
        return projectRepository.findAll();
    }

    @Transactional
    public Project createWithTailoredArtifacts(Project project) {
        Project saved = projectRepository.save(project);
        List<ProjectArtifact> artifacts = tailoringService.generateInitialArtifacts(saved);
        artifactRepository.saveAll(artifacts);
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

        return artifactRepository.save(artifact);
    }

    @Transactional
    public ProjectArtifact updateArtifact(
            Long projectId,
            Long artifactId,
            ArtifactStatus status,
            Boolean requiredByTailoring,
            String tailoringNotes
    ) {
        ProjectArtifact artifact = artifactRepository
                .findByIdAndProjectId(artifactId, projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Artifact " + artifactId + " not found for project " + projectId
                ));

        if (status != null) {
            artifact.setStatus(status);
        }
        if (requiredByTailoring != null) {
            artifact.setRequiredByTailoring(requiredByTailoring);
        }
        if (tailoringNotes != null) {
            String trimmed = tailoringNotes.trim();
            artifact.setTailoringNotes(trimmed.isEmpty() ? null : trimmed);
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

        project.setApproach(newApproach);
        Project savedProject = projectRepository.save(project);

        List<ProjectArtifact> existing = artifactRepository.findByProjectId(projectId);
        List<ProjectArtifact> recalculated = tailoringService.generateInitialArtifacts(savedProject);

        recalculated.forEach(fresh ->
                existing.stream()
                        .filter(current -> current.getArtifactType() == fresh.getArtifactType())
                        .findFirst()
                        .ifPresent(current -> {
                            current.setTitle(fresh.getTitle());
                            current.setRequiredByTailoring(fresh.isRequiredByTailoring());
                        })
        );

        artifactRepository.saveAll(existing);
        return savedProject;
    }
}