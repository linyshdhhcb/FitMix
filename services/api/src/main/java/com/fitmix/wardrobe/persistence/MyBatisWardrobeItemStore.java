package com.fitmix.wardrobe.persistence;

import com.fitmix.wardrobe.application.WardrobeItemStore;
import com.fitmix.wardrobe.domain.WardrobeItem;
import com.fitmix.wardrobe.domain.WardrobeItemStatus;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class MyBatisWardrobeItemStore implements WardrobeItemStore {
    private final WardrobeItemMapper mapper;

    public MyBatisWardrobeItemStore(WardrobeItemMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public void save(WardrobeItem item) {
        mapper.insert(toEntity(item));
    }

    @Override
    public List<WardrobeItem> findByUserId(UUID userId) {
        return mapper.findByUserId(userId).stream().map(this::toDomain).toList();
    }

    @Override
    public Optional<WardrobeItem> findByIdAndUserId(UUID id, UUID userId) {
        return Optional.ofNullable(mapper.findByIdAndUserId(id, userId)).map(this::toDomain);
    }

    private WardrobeItemEntity toEntity(WardrobeItem item) {
        WardrobeItemEntity entity = new WardrobeItemEntity();
        entity.setId(item.id());
        entity.setUserId(item.userId());
        entity.setOriginalFilename(item.originalFilename());
        entity.setOriginalObjectKey(item.originalObjectKey());
        entity.setMediaType(item.mediaType());
        entity.setSizeBytes(item.sizeBytes());
        entity.setStatus(item.status().name());
        entity.setCreatedAt(item.createdAt());
        entity.setUpdatedAt(item.updatedAt());
        return entity;
    }

    private WardrobeItem toDomain(WardrobeItemEntity entity) {
        return new WardrobeItem(
                entity.getId(), entity.getUserId(), entity.getOriginalFilename(),
                entity.getOriginalObjectKey(), entity.getMediaType(), entity.getSizeBytes(),
                WardrobeItemStatus.valueOf(entity.getStatus()), entity.getCreatedAt(), entity.getUpdatedAt()
        );
    }
}
