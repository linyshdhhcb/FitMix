package com.fitmix.analysis.api;

import com.fitmix.analysis.application.AnalysisImage;
import com.fitmix.analysis.application.AnalysisTaskService;
import com.fitmix.analysis.application.InvalidAnalysisImageException;
import com.fitmix.analysis.domain.AnalysisResult;
import com.fitmix.analysis.domain.AnalysisResultStatus;
import com.fitmix.analysis.domain.AnalysisResultType;
import com.fitmix.analysis.domain.AnalysisTask;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/analysis-tasks")
public class AnalysisTaskController {
    private final AnalysisTaskService taskService;

    public AnalysisTaskController(AnalysisTaskService taskService) {
        this.taskService = taskService;
    }

    @GetMapping
    public AnalysisHistoryResponse history(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "12") @Min(1) @Max(50) int size
    ) {
        List<AnalysisTask> tasks = taskService.history(userId(jwt), size + 1, (long) page * size);
        return new AnalysisHistoryResponse(tasks.stream().limit(size)
                .map(task -> new AnalysisHistoryResponse.Entry(
                        task.id(), task.sourceFilename(), task.status(), task.createdAt()))
                .toList(), tasks.size() > size);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.ACCEPTED)
    public AnalysisTaskResponse create(
            @AuthenticationPrincipal Jwt jwt,
            @RequestPart("file") MultipartFile file
    ) {
        try {
            AnalysisTask task = taskService.create(
                    userId(jwt), file.getOriginalFilename(), file.getContentType(),
                    file.getSize(), file.getInputStream()
            );
            return toResponse(task, taskService.results(userId(jwt), task.id()));
        } catch (IOException exception) {
            throw new InvalidAnalysisImageException("无法读取上传图片");
        }
    }

    @PostMapping("/{taskId}/rerun")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public AnalysisTaskResponse rerun(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID taskId) {
        UUID userId = userId(jwt);
        AnalysisTask task = taskService.rerun(userId, taskId);
        return toResponse(task, taskService.results(userId, task.id()));
    }

    @GetMapping("/{taskId}")
    public AnalysisTaskResponse get(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID taskId
    ) {
        UUID userId = userId(jwt);
        return toResponse(taskService.get(userId, taskId), taskService.results(userId, taskId));
    }

    @GetMapping("/{taskId}/source/image")
    public ResponseEntity<byte[]> sourceImage(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID taskId) {
        return imageResponse(taskService.sourceImage(userId(jwt), taskId));
    }

    @PutMapping("/{taskId}/results/{type}/library")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void saveToLibrary(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID taskId,
                              @PathVariable AnalysisResultType type) {
        taskService.saveToLibrary(userId(jwt), taskId, type);
    }

    @GetMapping("/library/{type}")
    public List<LibraryEntry> library(@AuthenticationPrincipal Jwt jwt, @PathVariable AnalysisResultType type) {
        return taskService.library(userId(jwt), type).stream()
                .map(item -> new LibraryEntry(item.id(), item.sourceFilename(), resultUrl(item.taskId(), type),
                        taskService.resultFilename(type, item.objectKey()), item.savedAt()))
                .toList();
    }

    public record LibraryEntry(UUID id, String sourceFilename, String imageUrl, String filename, Instant savedAt) { }

    @GetMapping("/{taskId}/results/{type}/image")
    public ResponseEntity<byte[]> image(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID taskId,
            @PathVariable AnalysisResultType type
    ) {
        return imageResponse(taskService.resultImage(userId(jwt), taskId, type));
    }

    private ResponseEntity<byte[]> imageResponse(AnalysisImage image) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(image.mediaType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline()
                        .filename(image.filename(), StandardCharsets.UTF_8)
                        .build()
                        .toString())
                .body(image.content());
    }

    private AnalysisTaskResponse toResponse(AnalysisTask task, List<AnalysisResult> results) {
        return new AnalysisTaskResponse(
                task.id(), task.sourceFilename(), "/api/v1/analysis-tasks/%s/source/image".formatted(task.id()),
                task.mediaType(), task.sizeBytes(), task.status(),
                results.stream().map(result -> new AnalysisResultResponse(
                        result.type(), result.status(),
                        result.status() == AnalysisResultStatus.COMPLETED
                                ? resultUrl(task.id(), result.type()) : null,
                        result.status() == AnalysisResultStatus.COMPLETED
                                ? taskService.resultFilename(result.type(), result.objectKey()) : null,
                        result.savedToLibrary(),
                        result.errorCode(), result.attemptCount()
                )).toList(),
                task.createdAt(), task.updatedAt()
        );
    }

    private String resultUrl(UUID taskId, AnalysisResultType type) {
        return "/api/v1/analysis-tasks/%s/results/%s/image".formatted(taskId, type);
    }

    private UUID userId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
