package com.be.tailorplan.api;

import com.be.tailorplan.domain.ArtifactDocument;
import com.be.tailorplan.enums.DocumentSourceType;
import com.be.tailorplan.service.ArtifactDocumentService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/v1/projects/{projectId}/artifacts/{artifactId}/documents")
public class ArtifactDocumentController {

    private final ArtifactDocumentService documentService;

    public ArtifactDocumentController(ArtifactDocumentService documentService) {
        this.documentService = documentService;
    }

    @GetMapping
    public List<ArtifactDocument> listDocuments(@PathVariable Long projectId, @PathVariable Long artifactId) {
        return documentService.list(projectId, artifactId);
    }

    @PostMapping("/link")
    @ResponseStatus(HttpStatus.CREATED)
    public ArtifactDocument addLink(
            @PathVariable Long projectId,
            @PathVariable Long artifactId,
            @RequestBody LinkDocumentRequest request
    ) {
        return documentService.addLink(projectId, artifactId, request.title(), request.externalUrl());
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ArtifactDocument upload(
            @PathVariable Long projectId,
            @PathVariable Long artifactId,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "title", required = false) String title
    ) {
        return documentService.upload(projectId, artifactId, title, file);
    }

    @PostMapping("/create")
    @ResponseStatus(HttpStatus.CREATED)
    public ArtifactDocument create(
            @PathVariable Long projectId,
            @PathVariable Long artifactId,
            @RequestBody CreateDocumentRequest request
    ) {
        return documentService.create(projectId, artifactId, request.title(), request.content());
    }

    @GetMapping("/{docId}/download")
    public ResponseEntity<byte[]> download(
            @PathVariable Long projectId,
            @PathVariable Long artifactId,
            @PathVariable Long docId
    ) {
        ArtifactDocument document = documentService.get(projectId, artifactId, docId);

        byte[] body;
        String fileName;
        MediaType mediaType;
        if (document.getSourceType() == DocumentSourceType.UPLOADED) {
            body = document.getData() != null ? document.getData() : new byte[0];
            fileName = document.getFileName();
            mediaType = parseMediaType(document.getMimeType());
        } else if (document.getSourceType() == DocumentSourceType.CREATED) {
            body = (document.getContent() != null ? document.getContent() : "").getBytes(StandardCharsets.UTF_8);
            fileName = document.getTitle().replaceAll("[\\\\/:*?\"<>|]", "_") + ".md";
            mediaType = new MediaType("text", "markdown", StandardCharsets.UTF_8);
        } else {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Linked documents cannot be downloaded; open the external URL instead"
            );
        }

        return ResponseEntity.ok()
                .contentType(mediaType)
                .contentLength(body.length)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(fileName, StandardCharsets.UTF_8)
                        .build()
                        .toString())
                .body(body);
    }

    @PatchMapping("/{docId}")
    public ArtifactDocument update(
            @PathVariable Long projectId,
            @PathVariable Long artifactId,
            @PathVariable Long docId,
            @RequestBody UpdateDocumentRequest request
    ) {
        return documentService.update(projectId, artifactId, docId, request.title(), request.content());
    }

    @DeleteMapping("/{docId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @PathVariable Long projectId,
            @PathVariable Long artifactId,
            @PathVariable Long docId
    ) {
        documentService.delete(projectId, artifactId, docId);
    }

    private static MediaType parseMediaType(String mimeType) {
        try {
            return mimeType != null ? MediaType.parseMediaType(mimeType) : MediaType.APPLICATION_OCTET_STREAM;
        } catch (IllegalArgumentException e) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }
    }

    public record LinkDocumentRequest(String title, String externalUrl) {
    }

    public record CreateDocumentRequest(String title, String content) {
    }

    public record UpdateDocumentRequest(String title, String content) {
    }
}
