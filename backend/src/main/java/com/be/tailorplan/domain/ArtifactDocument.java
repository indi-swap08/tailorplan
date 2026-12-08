package com.be.tailorplan.domain;

import com.be.tailorplan.enums.DocumentSourceType;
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
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Living documentation attached to a {@link ProjectArtifact}: an external / Google Drive link,
 * an uploaded file (stored in the database), or a document authored in-app.
 */
@Entity
@Table(name = "artifact_documents")
public class ArtifactDocument {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "artifact_id", nullable = false)
    @JsonIgnore
    private ProjectArtifact artifact;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DocumentSourceType sourceType;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(length = 2000)
    private String externalUrl;

    @Column(length = 255)
    private String fileName;

    @Column(length = 150)
    private String mimeType;

    private Long fileSize;

    @Lob
    @Column(name = "data")
    @JsonIgnore
    private byte[] data;

    @Lob
    @Column(columnDefinition = "TEXT")
    private String content;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    public ArtifactDocument() {
    }

    public ArtifactDocument(ProjectArtifact artifact, DocumentSourceType sourceType, String title) {
        this.artifact = artifact;
        this.sourceType = sourceType;
        this.title = title;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public ProjectArtifact getArtifact() {
        return artifact;
    }

    public Long getArtifactId() {
        return artifact != null ? artifact.getId() : null;
    }

    public DocumentSourceType getSourceType() {
        return sourceType;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getExternalUrl() {
        return externalUrl;
    }

    public void setExternalUrl(String externalUrl) {
        this.externalUrl = externalUrl;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public String getMimeType() {
        return mimeType;
    }

    public void setMimeType(String mimeType) {
        this.mimeType = mimeType;
    }

    public Long getFileSize() {
        return fileSize;
    }

    public void setFileSize(Long fileSize) {
        this.fileSize = fileSize;
    }

    public byte[] getData() {
        return data;
    }

    public void setData(byte[] data) {
        this.data = data;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
