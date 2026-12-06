package com.be.tailorplan.api;

import com.be.tailorplan.domain.Project;
import com.be.tailorplan.enums.DevelopmentApproach;
import com.be.tailorplan.service.ProjectService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/projects")
public class ProjectController {

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @GetMapping
    public List<Project> listProjects() {
        return projectService.findAll();
    }

    @PostMapping
    public ResponseEntity<Project> createProject(@Valid @RequestBody CreateProjectRequest request) {
        Project project = new Project(
                request.code().trim(),
                request.name().trim(),
                request.sponsorName().trim(),
                request.pmName().trim(),
                request.approach()
        );
        Project created = projectService.createWithTailoredArtifacts(project);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    public record CreateProjectRequest(
            @NotBlank String code,
            @NotBlank String name,
            @NotBlank String sponsorName,
            @NotBlank String pmName,
            @NotNull DevelopmentApproach approach
    ) {
    }

    @PatchMapping("/{projectId}/approach")
    public Project updateApproach(
            @PathVariable Long projectId,
            @Valid @RequestBody UpdateApproachRequest request
    ) {
        return projectService.updateApproachAndRetailor(projectId, request.approach());
    }

    public record UpdateApproachRequest(@NotNull DevelopmentApproach approach) {
    }
}