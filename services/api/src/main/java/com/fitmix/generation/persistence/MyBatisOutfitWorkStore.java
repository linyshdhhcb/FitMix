package com.fitmix.generation.persistence;

import com.fitmix.generation.application.OutfitWorkStore;
import com.fitmix.generation.domain.OutfitWork;
import com.fitmix.provider.domain.ReferenceImageRole;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class MyBatisOutfitWorkStore implements OutfitWorkStore {
    private final OutfitWorkMapper mapper;
    private final OutfitWorkReferenceMapper referenceMapper;

    public MyBatisOutfitWorkStore(OutfitWorkMapper mapper, OutfitWorkReferenceMapper referenceMapper) {
        this.mapper = mapper;
        this.referenceMapper = referenceMapper;
    }

    @Override
    @Transactional
    public void save(OutfitWork work) {
        mapper.insert(toEntity(work));
        for (OutfitWork.OutfitWorkReference reference : work.references()) {
            OutfitWorkReferenceEntity entity = new OutfitWorkReferenceEntity();
            entity.setId(UUID.randomUUID());
            entity.setWorkId(work.id());
            entity.setRole(reference.role().name());
            entity.setObjectKey(reference.objectKey());
            entity.setFilename(reference.filename());
            entity.setMediaType(reference.mediaType());
            entity.setSizeBytes(reference.sizeBytes());
            referenceMapper.insert(entity);
        }
    }

    @Override
    public List<OutfitWork> findByUserId(UUID userId) {
        return mapper.findByUserId(userId).stream().map(entity -> toDomain(entity, referenceMapper.findByWorkId(entity.getId()))).toList();
    }

    @Override
    public Optional<OutfitWork> findByIdAndUserId(UUID id, UUID userId) {
        return Optional.ofNullable(mapper.findByIdAndUserId(id, userId))
                .map(entity -> toDomain(entity, referenceMapper.findByWorkId(entity.getId())));
    }

    private OutfitWorkEntity toEntity(OutfitWork work) {
        OutfitWorkEntity entity = new OutfitWorkEntity();
        entity.setId(work.id()); entity.setUserId(work.userId()); entity.setObjectKey(work.objectKey());
        entity.setMediaType(work.mediaType()); entity.setOutputSizeBytes(work.outputSizeBytes());
        entity.setProvider(work.provider()); entity.setModel(work.model());
        entity.setPrompt(work.prompt()); entity.setCreatedAt(work.createdAt());
        return entity;
    }

    private OutfitWork toDomain(OutfitWorkEntity entity, List<OutfitWorkReferenceEntity> references) {
        List<OutfitWork.OutfitWorkReference> domainReferences = references.stream()
                .map(reference -> new OutfitWork.OutfitWorkReference(
                        ReferenceImageRole.valueOf(reference.getRole()), reference.getObjectKey(),
                        reference.getFilename(), reference.getMediaType(), reference.getSizeBytes()
                )).toList();
        return new OutfitWork(
                entity.getId(), entity.getUserId(), entity.getObjectKey(), entity.getMediaType(),
                entity.getOutputSizeBytes(), entity.getProvider(), entity.getModel(), entity.getPrompt(),
                entity.getCreatedAt(), domainReferences
        );
    }
}
