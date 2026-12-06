package com.be.tailorplan.service;

import com.be.tailorplan.domain.Project;
import com.be.tailorplan.domain.ProjectArtifact;
import com.be.tailorplan.enums.ArtifactStatus;
import com.be.tailorplan.enums.ArtifactType;
import com.be.tailorplan.enums.DevelopmentApproach;
import com.be.tailorplan.enums.FocusArea;
import com.be.tailorplan.enums.PerformanceDomain;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class ProjectServiceAddArtifactTests {

    @Autowired
    private ProjectService projectService;

    private Project newProject(String code) {
        return projectService.createWithTailoredArtifacts(
                new Project(code, "Test " + code, "Sponsor", "PM", DevelopmentApproach.PREDICTIVE)
        );
    }

    @Test
    void addsCustomArtifactAndKeepsItOnRetailoring() {
        Project project = newProject("ADD-1");
        int initialCount = projectService.getArtifactsForProject(project.getId()).size();

        ProjectArtifact created = projectService.addArtifact(
                project.getId(),
                FocusArea.PLANNING,
                PerformanceDomain.SCOPE,
                null,
                "  Quality Management Plan  ",
                false,
                ArtifactStatus.DRAFT,
                " needed for audit "
        );

        assertNotNull(created.getId());
        assertEquals(ArtifactType.CUSTOM, created.getArtifactType());
        assertEquals("Quality Management Plan", created.getTitle());
        assertFalse(created.isRequiredByTailoring());
        assertEquals(ArtifactStatus.DRAFT, created.getStatus());
        assertEquals("needed for audit", created.getTailoringNotes());
        assertEquals(initialCount + 1, projectService.getArtifactsForProject(project.getId()).size());

        projectService.updateApproachAndRetailor(project.getId(), DevelopmentApproach.ADAPTIVE);

        ProjectArtifact after = projectService.getArtifactsForProject(project.getId()).stream()
                .filter(a -> a.getId().equals(created.getId()))
                .findFirst()
                .orElseThrow();
        assertEquals("Quality Management Plan", after.getTitle());
        assertFalse(after.isRequiredByTailoring());
        assertEquals(ArtifactStatus.DRAFT, after.getStatus());
        assertEquals("needed for audit", after.getTailoringNotes());
    }

    @Test
    void rejectsBlankTitle() {
        Project project = newProject("ADD-2");
        assertThrows(ResponseStatusException.class, () -> projectService.addArtifact(
                project.getId(), FocusArea.PLANNING, PerformanceDomain.RISK, null, "   ", true, null, null
        ));
    }

    @Test
    void rejectsUnknownProject() {
        assertThrows(ResponseStatusException.class, () -> projectService.addArtifact(
                999_999L, FocusArea.PLANNING, PerformanceDomain.RISK, null, "X", true, null, null
        ));
    }
}
