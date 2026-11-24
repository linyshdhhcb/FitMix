package com.fitmix.wardrobe.api;

import com.fitmix.wardrobe.application.InvalidWardrobeImageException;
import com.fitmix.wardrobe.application.WardrobeImage;
import com.fitmix.wardrobe.application.WardrobeService;
import com.fitmix.wardrobe.domain.WardrobeItem;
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
@RequestMapping("/api/v1/wardrobe/items")
public class WardrobeController {
    private final WardrobeService wardrobeService;

    public WardrobeController(WardrobeService wardrobeService) {
        this.wardrobeService = wardrobeService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public WardrobeItemResponse upload(
            @AuthenticationPrincipal Jwt jwt,
            @RequestPart("file") MultipartFile file
    ) {
        try {
            WardrobeItem item = wardrobeService.upload(
                    userId(jwt), file.getOriginalFilename(), file.getContentType(),
                    file.getSize(), file.getInputStream()
            );
            return toResponse(item);
        } catch (IOException exception) {
            throw new InvalidWardrobeImageException("无法读取上传图片");
        }
    }

    @GetMapping
    public List<WardrobeItemResponse> list(@AuthenticationPrincipal Jwt jwt) {
        return wardrobeService.list(userId(jwt)).stream().map(this::toResponse).toList();
    }

    @GetMapping("/{itemId}/original")
    public ResponseEntity<byte[]> original(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID itemId
    ) {
        WardrobeImage image = wardrobeService.originalImage(userId(jwt), itemId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(image.mediaType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline()
                        .filename(image.filename(), StandardCharsets.UTF_8)
                        .build()
                        .toString())
                .body(image.content());
    }

    private WardrobeItemResponse toResponse(WardrobeItem item) {
        return new WardrobeItemResponse(
                item.id(), item.originalFilename(), item.mediaType(), item.sizeBytes(), item.status(),
                "/api/v1/wardrobe/items/%s/original".formatted(item.id()), item.createdAt()
        );
    }

    private UUID userId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
