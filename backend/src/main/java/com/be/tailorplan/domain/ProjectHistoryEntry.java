package com.be.tailorplan.domain;

import com.be.tailorplan.enums.HistoryEntryType;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * A single audit-trail or comment entry in a {@link Project}'s history,
 * optionally scoped to one {@link ProjectArtifact}.
 */
@Entity
@Table(name = "project_history_entries")
public class ProjectHistoryEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    @JsonIgnore
    private Project project;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "artifact_id")
    @JsonIgnore
    private ProjectArtifact artifact;

    /** Snapshot of the artifact title at the time of the entry, so the feed stays readable. */
    @Column(length = 150)
    private String artifactTitle;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private HistoryEntryType entryType;

    @Column(length = 120)
    private String actorName;

    @Column(nullable = false, length = 2000)
    private String summary;

    @Column(length = 500)
    private String previousValue;

    @Column(length = 500)
    private String newValue;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    public ProjectHistoryEntry() {
    }

    public ProjectHistoryEntry(
            Project project,
            ProjectArtifact artifact,
            HistoryEntryType entryType,
            String actorName,
            String summary,
            String previousValue,
            String newValue
    ) {
        this.project = project;
        this.artifact = artifact;
        this.artifactTitle = artifact != null ? artifact.getTitle() : null;
        this.entryType = entryType;
        this.actorName = actorName;
        this.summary = summary;
        this.previousValue = previousValue;
        this.newValue = newValue;
    }

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public Long getId() {
        return id;
    }

    public Project getProject() {
        return project;
    }

    public ProjectArtifact getArtifact() {
        return artifact;
    }

    public Long getProjectId() {
        return project != null ? project.getId() : null;
    }

    public Long getArtifactId() {
        return artifact != null ? artifact.getId() : null;
    }

    public String getArtifactTitle() {
        return artifactTitle;
    }

    public HistoryEntryType getEntryType() {
        return entryType;
    }

    public String getActorName() {
        return actorName;
    }

    public String getSummary() {
        return summary;
    }

    public String getPreviousValue() {
        return previousValue;
    }

    public String getNewValue() {
        return newValue;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
