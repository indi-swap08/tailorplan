package com.be.tailorplan.repository;

import com.be.tailorplan.domain.ProjectArtifact;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProjectArtifactRepository extends JpaRepository<ProjectArtifact, Long> {
    List<ProjectArtifact> findByProjectId(Long projectId);
    Optional<ProjectArtifact> findByIdAndProjectId(Long id, Long projectId);
}