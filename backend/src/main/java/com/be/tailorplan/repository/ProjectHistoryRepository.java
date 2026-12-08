package com.be.tailorplan.repository;

import com.be.tailorplan.domain.ProjectHistoryEntry;
import com.be.tailorplan.enums.HistoryEntryType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ProjectHistoryRepository extends JpaRepository<ProjectHistoryEntry, Long> {

    @Query("""
            select h from ProjectHistoryEntry h
            where h.project.id = :projectId
              and (:entryType is null or h.entryType = :entryType)
              and (:artifactId is null or h.artifact.id = :artifactId)
            order by h.createdAt desc, h.id desc
            """)
    List<ProjectHistoryEntry> search(
            @Param("projectId") Long projectId,
            @Param("entryType") HistoryEntryType entryType,
            @Param("artifactId") Long artifactId
    );
}
