package com.be.tailorplan.api;

import com.be.tailorplan.domain.ProjectArtifact;
import com.be.tailorplan.enums.ArtifactStatus;
import com.be.tailorplan.enums.ArtifactType;
import com.be.tailorplan.enums.FocusArea;
import com.be.tailorplan.enums.PerformanceDomain;
import com.be.tailorplan.service.ProjectService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/projects/{projectId}/artifacts")
public class ArtifactController {

    private final ProjectService projectService;

    public ArtifactController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @GetMapping
    public List<ProjectArtifact> listArtifacts(@PathVariable Long projectId) {
        return projectService.getArtifactsForProject(projectId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProjectArtifact createArtifact(
            @PathVariable Long projectId,
            @RequestBody CreateArtifactRequest request
    ) {
        return projectService.addArtifact(
                projectId,
                request.focusArea(),
                request.performanceDomain(),
                request.artifactType(),
                request.title(),
                request.requiredByTailoring(),
                request.status(),
                request.tailoringNotes()
        );
    }

    @PatchMapping("/{artifactId}")
    public ProjectArtifact updateArtifact(
            @PathVariable Long projectId,
            @PathVariable Long artifactId,
            @RequestBody UpdateArtifactRequest request
    ) {
        return projectService.updateArtifact(
                projectId,
                artifactId,
                request.status(),
                request.requiredByTailoring(),
                request.tailoringNotes(),
                request.content()
        );
    }

    public record CreateArtifactRequest(
            FocusArea focusArea,
            PerformanceDomain performanceDomain,
            ArtifactType artifactType,
            String title,
            Boolean requiredByTailoring,
            ArtifactStatus status,
            String tailoringNotes
    ) {
    }

    public record UpdateArtifactRequest(
            ArtifactStatus status,
            Boolean requiredByTailoring,
            String tailoringNotes,
            String content
    ) {
    }
}