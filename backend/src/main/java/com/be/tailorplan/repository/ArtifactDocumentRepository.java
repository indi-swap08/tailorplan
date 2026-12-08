package com.be.tailorplan.repository;

import com.be.tailorplan.domain.ArtifactDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ArtifactDocumentRepository extends JpaRepository<ArtifactDocument, Long> {

    @Query("select d from ArtifactDocument d where d.artifact.id = :artifactId order by d.createdAt desc, d.id desc")
    List<ArtifactDocument> findByArtifact(@Param("artifactId") Long artifactId);

    @Query("select d from ArtifactDocument d where d.id = :id and d.artifact.id = :artifactId")
    Optional<ArtifactDocument> findByIdAndArtifact(@Param("id") Long id, @Param("artifactId") Long artifactId);
}
