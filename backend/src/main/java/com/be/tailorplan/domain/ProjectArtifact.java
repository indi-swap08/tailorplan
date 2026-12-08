package com.be.tailorplan.domain;

import com.be.tailorplan.enums.ArtifactStatus;
import com.be.tailorplan.enums.ArtifactType;
import com.be.tailorplan.enums.FocusArea;
import com.be.tailorplan.enums.PerformanceDomain;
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
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * A planning artifact (document, plan, or register) that belongs to a single {@link Project}.
 * <p>
 * Each artifact is classified by:
 * <ul>
 *   <li>{@link #focusArea} – the lifecycle focus area it belongs to ({@code INITIATING} or {@code PLANNING}).</li>
 *   <li>{@link #performanceDomain} – one of the seven performance domains:
 *       {@code GOVERNANCE}, {@code SCOPE}, {@code SCHEDULE}, {@code FINANCE},
 *       {@code STAKEHOLDERS}, {@code RESOURCES}, {@code RISK}.</li>
 *   <li>{@link #artifactType} – the kind of artifact it represents
 *       (e.g. {@code SCHEDULE_MANAGEMENT_PLAN} in the {@code SCHEDULE} domain).</li>
 * </ul>
 * In addition, each artifact carries:
 * <ul>
 *   <li>{@link #title} – a readable label that matches the project's delivery approach
 *       (e.g. "Product Backlog &amp; Roadmap" for agile vs. "Work Breakdown Structure (WBS)" for predictive).</li>
 *   <li>{@link #requiredByTailoring} – {@code true} if tailoring selected this artifact for the project's approach;
 *       {@code false} if it was tailored out or is optional.</li>
 *   <li>{@link #status} – progress state, {@link ArtifactStatus#NOT_STARTED} by default.</li>
 * </ul>
 */
@Entity
@Table(name = "project_artifacts")
public class ProjectArtifact {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    @JsonIgnore
    private Project project;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private FocusArea focusArea;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private PerformanceDomain performanceDomain;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private ArtifactType artifactType;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(nullable = false)
    private boolean requiredByTailoring;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ArtifactStatus status = ArtifactStatus.NOT_STARTED;

    public ProjectArtifact() {
    }

    public ProjectArtifact(
            Project project,
            FocusArea focusArea,
            PerformanceDomain performanceDomain,
            ArtifactType artifactType,
            String title,
            boolean requiredByTailoring
    ) {
        this.project = project;
        this.focusArea = focusArea;
        this.performanceDomain = performanceDomain;
        this.artifactType = artifactType;
        this.title = title;
        this.requiredByTailoring = requiredByTailoring;
        this.status = ArtifactStatus.NOT_STARTED;
    }

    @Column(length = 500)
    private String tailoringNotes;

    @Lob
    @Column(columnDefinition = "TEXT")
    private String content;

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getTailoringNotes() {
        return tailoringNotes;
    }

    public void setTailoringNotes(String tailoringNotes) {
        this.tailoringNotes = tailoringNotes;
    }

    public Long getId() {
        return id;
    }

    public Project getProject() {
        return project;
    }

    public void setProject(Project project) {
        this.project = project;
    }

    public FocusArea getFocusArea() {
        return focusArea;
    }

    public PerformanceDomain getPerformanceDomain() {
        return performanceDomain;
    }

    public ArtifactType getArtifactType() {
        return artifactType;
    }

    public String getTitle() {
        return title;
    }
    public void setTitle(String title) {
        this.title = title;
    }

    public boolean isRequiredByTailoring() {
        return requiredByTailoring;
    }

    public void setRequiredByTailoring(boolean requiredByTailoring) {
        this.requiredByTailoring = requiredByTailoring;
    }

    public ArtifactStatus getStatus() {
        return status;
    }

    public void setStatus(ArtifactStatus status) {
        this.status = status;
    }
}