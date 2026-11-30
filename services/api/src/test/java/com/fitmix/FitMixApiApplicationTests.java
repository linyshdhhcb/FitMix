package com.fitmix;

import com.fitmix.analysis.application.AnalysisTaskNotFoundException;
import com.fitmix.analysis.application.AnalysisTaskService;
import com.fitmix.analysis.application.AnalysisTaskStore;
import com.fitmix.analysis.domain.AnalysisResult;
import com.fitmix.analysis.domain.AnalysisResultStatus;
import com.fitmix.analysis.domain.AnalysisResultType;
import com.fitmix.analysis.domain.AnalysisTask;
import com.fitmix.analysis.domain.AnalysisTaskStatus;
import com.fitmix.generation.application.OutfitWorkStore;
import com.fitmix.generation.domain.OutfitGenerationRun;
import com.fitmix.generation.domain.OutfitWork;
import com.fitmix.storage.application.ObjectStoragePort;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import com.baomidou.mybatisplus.autoconfigure.MybatisPlusProperties;
import com.fitmix.common.persistence.PersistenceTypeHandlerConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.StatementCallback;
import org.springframework.test.context.ActiveProfiles;
import com.fitmix.user.application.UserAccountStore;
import com.fitmix.auth.application.RefreshTokenService;
import com.fitmix.auth.domain.AuthClientType;
import com.fitmix.auth.application.EmailChallengeStore;
import com.fitmix.auth.application.AccessTokenService;
import com.fitmix.auth.domain.ChallengeStatus;
import com.fitmix.auth.domain.EmailLoginChallenge;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayInputStream;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ActiveProfiles("test")
@SpringBootTest
class FitMixApiApplicationTests {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private MybatisPlusProperties mybatisPlusProperties;

    @Autowired
    private UserAccountStore userAccountStore;

    @Autowired
    private RefreshTokenService refreshTokenService;

    @Autowired
    private EmailChallengeStore emailChallengeStore;

    @Autowired
    private AccessTokenService accessTokenService;

    @Autowired
    private JwtDecoder jwtDecoder;

    @Autowired
    private AnalysisTaskStore analysisTaskStore;

    @Autowired
    private AnalysisTaskService analysisTaskService;

    @Autowired
    private ObjectStoragePort objectStorage;

    @Autowired
    private OutfitWorkStore outfitWorkStore;

    @Test
    @Transactional
    void persistsOutfitRunStatesAndFiltersHistoryByOwner() {
        Instant now = Instant.now();
        var owner = userAccountStore.findOrCreateByEmail("outfit-owner@fitmix.test", now);
        var other = userAccountStore.findOrCreateByEmail("outfit-other@fitmix.test", now);
        UUID finished = UUID.randomUUID();
        UUID failed = UUID.randomUUID();
        outfitWorkStore.startRun(finished, owner.id(), "first", now);
        assertThat(outfitWorkStore.findRuns(owner.id(), 12, 0)).singleElement()
                .satisfies(run -> assertThat(run.status()).isEqualTo(OutfitGenerationRun.Status.PROCESSING));
        outfitWorkStore.save(new OutfitWork(finished, owner.id(), "test/" + finished, "image/png", 2,
                "fake", "fake-model", "first", now.plusSeconds(1), List.of()));
        outfitWorkStore.startRun(failed, owner.id(), "second", now.plusSeconds(2));
        outfitWorkStore.failRun(failed, "GENERATION_FAILED", now.plusSeconds(3));

        assertThat(outfitWorkStore.findRuns(owner.id(), 12, 0)).extracting(OutfitGenerationRun::status)
                .containsExactly(OutfitGenerationRun.Status.FAILED, OutfitGenerationRun.Status.COMPLETED);
        assertThat(outfitWorkStore.findRuns(owner.id(), 1, 1)).extracting(OutfitGenerationRun::id)
                .containsExactly(finished);
        assertThat(outfitWorkStore.findByIdAndUserId(finished, owner.id())).isPresent();
        assertThat(outfitWorkStore.findRuns(other.id(), 12, 0)).isEmpty();
    }

    @Test
    @Transactional
    void historyRestoresPersistedSourceAndResultsOnlyForTheirOwner() {
        Instant now = Instant.now();
        var owner = userAccountStore.findOrCreateByEmail("analysis-owner@fitmix.test", now);
        var other = userAccountStore.findOrCreateByEmail("analysis-other@fitmix.test", now);
        UUID taskId = UUID.randomUUID();
        String prefix = "test/analysis/" + taskId;
        String sourceKey = prefix + "/source.png";
        String resultKey = prefix + "/pose.png";
        byte[] source = {1, 2};
        byte[] result = {3, 4};
        objectStorage.put(sourceKey, new ByteArrayInputStream(source), source.length, "image/png");
        try {
            objectStorage.put(resultKey, new ByteArrayInputStream(result), result.length, "image/png");
            analysisTaskStore.create(
                    new AnalysisTask(taskId, owner.id(), sourceKey, "photo.png", "image/png",
                            source.length, AnalysisTaskStatus.COMPLETED, now, now),
                    List.of(new AnalysisResult(UUID.randomUUID(), taskId, AnalysisResultType.POSE,
                            AnalysisResultStatus.COMPLETED, resultKey, null, 1, now, now))
            );

            assertThat(analysisTaskService.history(owner.id(), 12, 0)).extracting(AnalysisTask::id)
                    .containsExactly(taskId);
            assertThat(analysisTaskService.history(other.id(), 12, 0)).isEmpty();
            assertThat(analysisTaskService.sourceImage(owner.id(), taskId).content()).containsExactly(source);
            assertThat(analysisTaskService.resultImage(owner.id(), taskId, AnalysisResultType.POSE).content())
                    .containsExactly(result);
            assertThatThrownBy(() -> analysisTaskService.sourceImage(other.id(), taskId))
                    .isInstanceOf(AnalysisTaskNotFoundException.class);
            assertThatThrownBy(() -> analysisTaskService.rerun(other.id(), taskId))
                    .isInstanceOf(AnalysisTaskNotFoundException.class);
            assertThatThrownBy(() -> analysisTaskService.saveToLibrary(other.id(), taskId, AnalysisResultType.POSE))
                    .isInstanceOf(AnalysisTaskNotFoundException.class);
            assertThatThrownBy(() -> analysisTaskService.saveToLibrary(owner.id(), taskId, AnalysisResultType.GARMENT))
                    .isInstanceOf(AnalysisTaskNotFoundException.class);
            analysisTaskService.saveToLibrary(owner.id(), taskId, AnalysisResultType.POSE);
            analysisTaskService.saveToLibrary(owner.id(), taskId, AnalysisResultType.POSE);
            assertThat(analysisTaskService.results(owner.id(), taskId)).allMatch(AnalysisResult::savedToLibrary);
            assertThat(analysisTaskService.library(owner.id(), AnalysisResultType.POSE))
                    .singleElement().satisfies(item -> assertThat(item.taskId()).isEqualTo(taskId));
            assertThat(analysisTaskService.library(other.id(), AnalysisResultType.POSE)).isEmpty();
            assertThat(analysisTaskService.library(owner.id(), AnalysisResultType.BACKGROUND)).isEmpty();

            AnalysisTask rerun = analysisTaskService.rerun(owner.id(), taskId);
            try {
                assertThat(rerun.id()).isNotEqualTo(taskId);
                assertThat(analysisTaskService.sourceImage(owner.id(), rerun.id()).content()).containsExactly(source);
                assertThat(analysisTaskService.get(owner.id(), taskId).status()).isEqualTo(AnalysisTaskStatus.COMPLETED);
                assertThat(analysisTaskService.results(owner.id(), rerun.id()))
                        .hasSize(3).allMatch(item -> item.status() == AnalysisResultStatus.PENDING);
            } finally {
                objectStorage.delete(rerun.sourceObjectKey());
            }
        } finally {
            objectStorage.delete(sourceKey);
            objectStorage.delete(resultKey);
        }
    }

    @Test
    void contextLoads() {
        // 逐表查询 COUNT(*)，在 PostgreSQL 和 SQLite 上都能执行，表不存在时会直接失败。
        assertThat(countRows("email_login_challenge")).isNotNull();
        assertThat(countRows("app_user")).isNotNull();
        assertThat(countRows("auth_session")).isNotNull();
        assertThat(countRows("wardrobe_item")).isNotNull();
        assertThat(countRows("analysis_task")).isNotNull();
        assertThat(countRows("analysis_result")).isNotNull();
        assertThat(countRows("analysis_library_item")).isNotNull();
        assertThat(countRows("outfit_work")).isNotNull();
        assertThat(countRows("outfit_work_reference")).isNotNull();
        assertThat(countRows("outfit_generation_run")).isNotNull();
    }

    @Test
    void testDatabaseUsesSqliteHandlersAndEnforcesForeignKeys() {
        assertThat(mybatisPlusProperties.getTypeHandlersPackage())
                .isEqualTo(PersistenceTypeHandlerConfiguration.SQLITE_HANDLERS_PACKAGE);
        assertThat(foreignKeysEnabled()).isEqualTo(1);

        assertThatThrownBy(() -> jdbcTemplate.update(
                "INSERT INTO analysis_result"
                        + " (id, task_id, result_type, status, attempt_count, created_at, updated_at)"
                        + " VALUES (?, ?, ?, ?, ?, ?, ?)",
                UUID.randomUUID().toString(), UUID.randomUUID().toString(), "POSE", "PENDING", 0,
                "2026-01-01T00:00:00.000000Z", "2026-01-01T00:00:00.000000Z"))
                .isInstanceOf(DataAccessException.class);
    }

    private Integer foreignKeysEnabled() {
        return jdbcTemplate.execute((StatementCallback<Integer>) statement -> {
            try (var resultSet = statement.executeQuery("PRAGMA foreign_keys")) {
                return resultSet.next() ? resultSet.getInt(1) : null;
            }
        });
    }

    private Long countRows(String table) {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM " + table, Long.class);
    }

    @Test
    void userStoreFindsExistingAccountAfterInsert() {
        var created = userAccountStore.findOrCreateByEmail("integration@fitmix.test", java.time.Instant.now());
        var existing = userAccountStore.findOrCreateByEmail("integration@fitmix.test", java.time.Instant.now());

        assertThat(existing.id()).isEqualTo(created.id());
    }

    @Test
    void refreshTokenCanBeRotatedThroughMyBatisStore() {
        var user = userAccountStore.findOrCreateByEmail("session@fitmix.test", java.time.Instant.now());
        var issued = refreshTokenService.create(user.id(), AuthClientType.NATIVE, "Integration test");
        var rotated = refreshTokenService.rotate(issued.value());

        assertThat(rotated.sessionId()).isEqualTo(issued.sessionId());
        assertThat(rotated.value()).isNotEqualTo(issued.value());
    }

    @Test
    void emailChallengeCanBeStoredThroughMyBatisPlus() {
        var now = java.time.Instant.now();
        var challenge = new EmailLoginChallenge(
                java.util.UUID.randomUUID(), "persistence@fitmix.test", "0".repeat(64),
                ChallengeStatus.PENDING, now.plusSeconds(600), 0, now, null
        );

        emailChallengeStore.save(challenge);

        assertThat(emailChallengeStore.findLatestActive(challenge.normalizedEmail()))
                .map(EmailLoginChallenge::id)
                .contains(challenge.id());
    }

    @Test
    void issuedAccessTokenCanBeDecoded() {
        var user = userAccountStore.findOrCreateByEmail("jwt@fitmix.test", java.time.Instant.now());
        var accessToken = accessTokenService.issue(user);

        var jwt = jwtDecoder.decode(accessToken.value());

        assertThat(jwt.getSubject()).isEqualTo(user.id().toString());
        assertThat(jwt.getClaimAsString("email")).isEqualTo(user.email());
    }
}
