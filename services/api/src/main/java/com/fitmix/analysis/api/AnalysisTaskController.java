package com.fitmix.analysis.api;

import com.fitmix.analysis.application.AnalysisImage;
import com.fitmix.analysis.application.AnalysisTaskService;
import com.fitmix.analysis.application.InvalidAnalysisImageException;
import com.fitmix.analysis.domain.AnalysisResult;
import com.fitmix.analysis.domain.AnalysisResultStatus;
import com.fitmix.analysis.domain.AnalysisResultType;
import com.fitmix.analysis.domain.AnalysisTask;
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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/analysis-tasks")
public class AnalysisTaskController {
    private final AnalysisTaskService taskService;

    public AnalysisTaskController(AnalysisTaskService taskService) {
        this.taskService = taskService;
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

    @GetMapping("/{taskId}")
    public AnalysisTaskResponse get(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID taskId
    ) {
        UUID userId = userId(jwt);
        return toResponse(taskService.get(userId, taskId), taskService.results(userId, taskId));
    }

    @GetMapping("/{taskId}/results/{type}/image")
    public ResponseEntity<byte[]> image(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID taskId,
            @PathVariable AnalysisResultType type
    ) {
        AnalysisImage image = taskService.resultImage(userId(jwt), taskId, type);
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
                task.id(), task.sourceFilename(), task.status(),
                results.stream().map(result -> new AnalysisResultResponse(
                        result.type(), result.status(),
                        result.status() == AnalysisResultStatus.COMPLETED
                                ? "/api/v1/analysis-tasks/%s/results/%s/image"
                                .formatted(task.id(), result.type())
                                : null,
                        result.errorCode(), result.attemptCount()
                )).toList(),
                task.createdAt(), task.updatedAt()
        );
    }

    private UUID userId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
