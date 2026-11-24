package com.fitmix.user.persistence;

import com.fitmix.user.application.UserAccountStore;
import com.fitmix.user.domain.UserAccount;
import com.fitmix.user.domain.UserStatus;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Repository
public class MyBatisUserAccountStore implements UserAccountStore {
    private final UserAccountMapper mapper;

    public MyBatisUserAccountStore(UserAccountMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public UserAccount findOrCreateByEmail(String email, Instant now) {
        mapper.insertIfAbsent(UUID.randomUUID(), email, now);
        UserAccountEntity entity = mapper.findByEmail(email);
        if (entity == null) {
            throw new IllegalStateException("Unable to load user after creation");
        }
        return toDomain(entity);
    }

    @Override
    public Optional<UserAccount> findById(UUID id) {
        return Optional.ofNullable(mapper.findById(id)).map(this::toDomain);
    }

    private UserAccount toDomain(UserAccountEntity entity) {
        return new UserAccount(
                entity.getId(),
                entity.getEmail(),
                UserStatus.valueOf(entity.getStatus()),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }
}
