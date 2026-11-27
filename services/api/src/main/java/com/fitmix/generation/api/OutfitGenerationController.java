package com.fitmix.generation.api;

import com.fitmix.generation.application.GenerationImage;
import com.fitmix.catalog.application.FetchedMaterial;
import com.fitmix.catalog.application.MaterialCatalogService;
import com.fitmix.catalog.domain.MaterialSlot;
import com.fitmix.generation.application.OutfitGenerationService;
import com.fitmix.generation.domain.OutfitGenerationRun;
import com.fitmix.generation.domain.OutfitWork;
import com.fitmix.provider.domain.ReferenceImageRole;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/works")
public class OutfitGenerationController {
    private final OutfitGenerationService service;
    private final MaterialCatalogService catalogService;

    public OutfitGenerationController(OutfitGenerationService service, MaterialCatalogService catalogService) {
        this.service = service;
        this.catalogService = catalogService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public OutfitWorkResponse generate(
            @AuthenticationPrincipal Jwt jwt,
            @RequestPart(value = "prompt", required = false) String prompt,
            @RequestPart(value = "faceId", required = false) String faceId,
            @RequestPart(value = "garmentId", required = false) String garmentId,
            @RequestPart(value = "poseId", required = false) String poseId,
            @RequestPart(value = "backgroundId", required = false) String backgroundId,
            @RequestPart(value = "face", required = false) MultipartFile face,
            @RequestPart(value = "garment", required = false) MultipartFile garment,
            @RequestPart(value = "pose", required = false) MultipartFile pose,
            @RequestPart(value = "background", required = false) MultipartFile background
    ) {
        try {
            List<GenerationImage> images = new ArrayList<>();
            add(images, faceId, face, MaterialSlot.FACE, ReferenceImageRole.FACE);
            add(images, garmentId, garment, MaterialSlot.GARMENT, ReferenceImageRole.GARMENT);
            add(images, poseId, pose, MaterialSlot.POSE, ReferenceImageRole.POSE);
            add(images, backgroundId, background, MaterialSlot.BACKGROUND, ReferenceImageRole.BACKGROUND);
            return toResponse(service.generate(userId(jwt), prompt, images));
        } catch (IOException exception) {
            throw new com.fitmix.generation.application.InvalidOutfitGenerationException("无法读取参考图片");
        }
    }

    @GetMapping
    public List<OutfitWorkResponse> list(@AuthenticationPrincipal Jwt jwt) {
        return service.list(userId(jwt)).stream().map(this::toResponse).toList();
    }

    @GetMapping("/history")
    public HistoryResponse history(@AuthenticationPrincipal Jwt jwt,
                                   @RequestParam(defaultValue = "0") @Min(0) int page,
                                   @RequestParam(defaultValue = "12") @Min(1) @Max(50) int size) {
        List<OutfitGenerationRun> runs = service.history(userId(jwt), size + 1, (long) page * size);
        return new HistoryResponse(runs.stream().limit(size).toList(), runs.size() > size);
    }

    @GetMapping("/{workId}")
    public OutfitWorkResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID workId) {
        return toResponse(service.get(userId(jwt), workId));
    }

    public record HistoryResponse(List<OutfitGenerationRun> items, boolean hasMore) { }

    @GetMapping("/{workId}/image")
    public ResponseEntity<byte[]> image(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID workId) {
        OutfitWork work = service.get(userId(jwt), workId);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(work.mediaType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline()
                        .filename(outputFilename(work), StandardCharsets.UTF_8).build().toString())
                .body(service.image(userId(jwt), workId));
    }

    @GetMapping("/{workId}/references/{role}/image")
    public ResponseEntity<byte[]> referenceImage(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID workId,
            @PathVariable String role
    ) {
        ReferenceImageRole imageRole = parseRole(role);
        OutfitWork.OutfitWorkReference reference = service.reference(userId(jwt), workId, imageRole);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(reference.mediaType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline()
                        .filename(reference.filename(), StandardCharsets.UTF_8).build().toString())
                .body(service.referenceImage(reference));
    }

    private void add(List<GenerationImage> images, String catalogId, MultipartFile file, MaterialSlot slot, ReferenceImageRole role) throws IOException {
        if (catalogId != null && !catalogId.isBlank()) {
            FetchedMaterial material = catalogService.fetchSelected(slot, catalogId);
            byte[] content = material.content();
            images.add(new GenerationImage(role, material.filename(), material.mediaType(), content.length, new ByteArrayInputStream(content)));
        } else if (file != null && !file.isEmpty()) {
            images.add(new GenerationImage(role, file.getOriginalFilename(), file.getContentType(), file.getSize(), file.getInputStream()));
        }
    }

    private OutfitWorkResponse toResponse(OutfitWork work) {
        List<OutfitWorkReferenceResponse> references = work.references().stream().map(reference ->
                new OutfitWorkReferenceResponse(
                        reference.role().name(), reference.filename(), reference.mediaType(), reference.sizeBytes(),
                        "/api/v1/works/%s/references/%s/image".formatted(work.id(), reference.role().name().toLowerCase(Locale.ROOT))
                )).toList();
        return new OutfitWorkResponse(
                work.id(), work.mediaType(), work.prompt(), "/api/v1/works/%s/image".formatted(work.id()),
                work.createdAt(), work.provider(), work.model(), work.outputSizeBytes(), outputFilename(work),
                1, references
        );
    }

    private String outputFilename(OutfitWork work) {
        String extension = switch (work.mediaType().toLowerCase(Locale.ROOT)) {
            case "image/jpeg" -> "jpg";
            case "image/webp" -> "webp";
            default -> "png";
        };
        return "work-%s.%s".formatted(work.id(), extension);
    }

    private ReferenceImageRole parseRole(String role) {
        try {
            return ReferenceImageRole.valueOf(role.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new com.fitmix.generation.application.OutfitWorkNotFoundException();
        }
    }

    private UUID userId(Jwt jwt) { return UUID.fromString(jwt.getSubject()); }
}
