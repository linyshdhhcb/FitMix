package com.fitmix.generation.persistence;

import com.fitmix.generation.application.OutfitWorkStore;
import com.fitmix.generation.domain.OutfitWork;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class MyBatisOutfitWorkStore implements OutfitWorkStore {
    private final OutfitWorkMapper mapper;

    public MyBatisOutfitWorkStore(OutfitWorkMapper mapper) { this.mapper = mapper; }

    @Override
    public void save(OutfitWork work) { mapper.insert(toEntity(work)); }

    @Override
    public List<OutfitWork> findByUserId(UUID userId) { return mapper.findByUserId(userId).stream().map(this::toDomain).toList(); }

    @Override
    public Optional<OutfitWork> findByIdAndUserId(UUID id, UUID userId) { return Optional.ofNullable(mapper.findByIdAndUserId(id, userId)).map(this::toDomain); }

    private OutfitWorkEntity toEntity(OutfitWork work) {
        OutfitWorkEntity entity = new OutfitWorkEntity();
        entity.setId(work.id()); entity.setUserId(work.userId()); entity.setObjectKey(work.objectKey());
        entity.setMediaType(work.mediaType()); entity.setPrompt(work.prompt()); entity.setCreatedAt(work.createdAt());
        return entity;
    }

    private OutfitWork toDomain(OutfitWorkEntity entity) {
        return new OutfitWork(entity.getId(), entity.getUserId(), entity.getObjectKey(), entity.getMediaType(), entity.getPrompt(), entity.getCreatedAt());
    }
}
