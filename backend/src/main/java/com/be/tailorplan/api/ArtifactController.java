package com.be.tailorplan.api;

import com.be.tailorplan.domain.ProjectArtifact;
import com.be.tailorplan.enums.ArtifactStatus;
import com.be.tailorplan.service.ProjectService;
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
                request.tailoringNotes()
        );
    }

    public record UpdateArtifactRequest(
            ArtifactStatus status,
            Boolean requiredByTailoring,
            String tailoringNotes
    ) {
    }
}