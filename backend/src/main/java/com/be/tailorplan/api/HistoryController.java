package com.be.tailorplan.api;

import com.be.tailorplan.domain.ProjectHistoryEntry;
import com.be.tailorplan.enums.HistoryEntryType;
import com.be.tailorplan.service.HistoryService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/projects/{projectId}")
public class HistoryController {

    private final HistoryService historyService;

    public HistoryController(HistoryService historyService) {
        this.historyService = historyService;
    }

    @GetMapping("/history")
    public List<ProjectHistoryEntry> listHistory(
            @PathVariable Long projectId,
            @RequestParam(required = false) HistoryEntryType entryType,
            @RequestParam(required = false) Long artifactId
    ) {
        return historyService.getHistory(projectId, entryType, artifactId);
    }

    @PostMapping("/comments")
    @ResponseStatus(HttpStatus.CREATED)
    public ProjectHistoryEntry addComment(
            @PathVariable Long projectId,
            @RequestBody CreateCommentRequest request
    ) {
        return historyService.addComment(
                projectId,
                request.authorName(),
                request.artifactId(),
                request.comment()
        );
    }

    public record CreateCommentRequest(
            String authorName,
            Long artifactId,
            String comment
    ) {
    }
}
