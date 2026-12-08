package com.be.tailorplan.service;

import com.be.tailorplan.domain.ArtifactDocument;
import com.be.tailorplan.domain.ProjectArtifact;
import com.be.tailorplan.enums.DocumentSourceType;
import com.be.tailorplan.enums.HistoryEntryType;
import com.be.tailorplan.repository.ArtifactDocumentRepository;
import com.be.tailorplan.repository.ProjectArtifactRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import java.util.Locale;

/**
 * Manages the living documentation (links, uploaded files and in-app documents) attached to artifacts.
 */
@Service
public class ArtifactDocumentService {

    static final int TITLE_MAX_LENGTH = 200;
    static final int URL_MAX_LENGTH = 2000;

    private final ArtifactDocumentRepository documentRepository;
    private final ProjectArtifactRepository artifactRepository;
    private final HistoryService historyService;

    public ArtifactDocumentService(
            ArtifactDocumentRepository documentRepository,
            ProjectArtifactRepository artifactRepository,
            HistoryService historyService
    ) {
        this.documentRepository = documentRepository;
        this.artifactRepository = artifactRepository;
        this.historyService = historyService;
    }

    @Transactional(readOnly = true)
    public List<ArtifactDocument> list(Long projectId, Long artifactId) {
        requireArtifact(projectId, artifactId);
        return documentRepository.findByArtifact(artifactId);
    }

    @Transactional
    public ArtifactDocument addLink(Long projectId, Long artifactId, String title, String externalUrl) {
        ProjectArtifact artifact = requireArtifact(projectId, artifactId);
        String url = validateUrl(externalUrl);

        ArtifactDocument document = new ArtifactDocument(
                artifact,
                DocumentSourceType.DRIVE_LINK,
                validateTitle(StringUtils.hasText(title) ? title : url)
        );
        document.setExternalUrl(url);
        return saveAdded(artifact, document);
    }

    @Transactional
    public ArtifactDocument upload(Long projectId, Long artifactId, String title, MultipartFile file) {
        ProjectArtifact artifact = requireArtifact(projectId, artifactId);
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "file is required and must not be empty");
        }

        String originalName = StringUtils.getFilename(file.getOriginalFilename());
        String fileName = StringUtils.hasText(originalName) ? originalName : "upload";

        ArtifactDocument document = new ArtifactDocument(
                artifact,
                DocumentSourceType.UPLOADED,
                validateTitle(StringUtils.hasText(title) ? title : fileName)
        );
        document.setFileName(fileName);
        document.setMimeType(StringUtils.hasText(file.getContentType())
                ? file.getContentType()
                : "application/octet-stream");
        document.setFileSize(file.getSize());
        try {
            document.setData(file.getBytes());
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not read uploaded file", e);
        }
        return saveAdded(artifact, document);
    }

    @Transactional
    public ArtifactDocument create(Long projectId, Long artifactId, String title, String content) {
        ProjectArtifact artifact = requireArtifact(projectId, artifactId);
        ArtifactDocument document = new ArtifactDocument(
                artifact,
                DocumentSourceType.CREATED,
                validateTitle(title)
        );
        document.setMimeType("text/markdown");
        document.setContent(content == null ? "" : content);
        return saveAdded(artifact, document);
    }

    @Transactional(readOnly = true)
    public ArtifactDocument get(Long projectId, Long artifactId, Long documentId) {
        requireArtifact(projectId, artifactId);
        return requireDocument(artifactId, documentId);
    }

    @Transactional
    public ArtifactDocument update(Long projectId, Long artifactId, Long documentId, String title, String content) {
        ProjectArtifact artifact = requireArtifact(projectId, artifactId);
        ArtifactDocument document = requireDocument(artifactId, documentId);

        if (content != null && document.getSourceType() != DocumentSourceType.CREATED) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "content can only be edited for documents created in TailorPlan"
            );
        }

        boolean changed = false;
        if (title != null) {
            String nextTitle = validateTitle(title);
            if (!nextTitle.equals(document.getTitle())) {
                document.setTitle(nextTitle);
                changed = true;
            }
        }
        if (content != null && !content.equals(document.getContent())) {
            document.setContent(content);
            changed = true;
        }

        if (changed) {
            documentRepository.save(document);
            historyService.record(
                    artifact.getProject(),
                    artifact,
                    HistoryEntryType.ARTIFACT_CONTENT_UPDATED,
                    "Document \"" + document.getTitle() + "\" updated on \"" + artifact.getTitle() + "\"",
                    null,
                    null
            );
        }
        return document;
    }

    @Transactional
    public void delete(Long projectId, Long artifactId, Long documentId) {
        ProjectArtifact artifact = requireArtifact(projectId, artifactId);
        ArtifactDocument document = requireDocument(artifactId, documentId);
        documentRepository.delete(document);
        historyService.record(
                artifact.getProject(),
                artifact,
                HistoryEntryType.DOCUMENT_REMOVED,
                describe(document) + " \"" + document.getTitle() + "\" removed from \"" + artifact.getTitle() + "\"",
                document.getTitle(),
                null
        );
    }

    private ArtifactDocument saveAdded(ProjectArtifact artifact, ArtifactDocument document) {
        ArtifactDocument saved = documentRepository.save(document);
        historyService.record(
                artifact.getProject(),
                artifact,
                HistoryEntryType.DOCUMENT_ADDED,
                describe(saved) + " \"" + saved.getTitle() + "\" added to \"" + artifact.getTitle() + "\"",
                null,
                saved.getTitle()
        );
        return saved;
    }

    private static String describe(ArtifactDocument document) {
        return switch (document.getSourceType()) {
            case DRIVE_LINK -> "Link";
            case UPLOADED -> "File";
            case CREATED -> "Document";
        };
    }

    private ProjectArtifact requireArtifact(Long projectId, Long artifactId) {
        return artifactRepository.findByIdAndProjectId(artifactId, projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Artifact " + artifactId + " not found for project " + projectId
                ));
    }

    private ArtifactDocument requireDocument(Long artifactId, Long documentId) {
        return documentRepository.findByIdAndArtifact(documentId, artifactId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Document " + documentId + " not found for artifact " + artifactId
                ));
    }

    private static String validateTitle(String title) {
        String trimmed = title == null ? "" : title.trim();
        if (trimmed.isEmpty() || trimmed.length() > TITLE_MAX_LENGTH) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "title is required and must be at most " + TITLE_MAX_LENGTH + " characters"
            );
        }
        return trimmed;
    }

    static String validateUrl(String externalUrl) {
        String trimmed = externalUrl == null ? "" : externalUrl.trim();
        if (trimmed.isEmpty() || trimmed.length() > URL_MAX_LENGTH) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "externalUrl is required and must be at most " + URL_MAX_LENGTH + " characters"
            );
        }
        try {
            URI uri = new URI(trimmed);
            String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
            if (!(scheme.equals("http") || scheme.equals("https")) || !StringUtils.hasText(uri.getHost())) {
                throw new URISyntaxException(trimmed, "must be an absolute http(s) URL");
            }
        } catch (URISyntaxException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "externalUrl must be a valid http(s) URL, e.g. https://drive.google.com/..."
            );
        }
        return trimmed;
    }
}
