package com.dappunq.integration;

import com.dappunq.TestUtils;
import com.dappunq.exception.PlayerNotFoundException;
import com.dappunq.exception.UserNotFoundException;
import com.dappunq.model.valuation.*;
import com.dappunq.persistence.*;
import com.dappunq.persistence.entities.LeagueEntity;
import com.dappunq.persistence.entities.PlayerEntity;
import com.dappunq.persistence.entities.TeamEntity;
import com.dappunq.persistence.entities.UserEntity;
import com.dappunq.service.ValuationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.EnumMap;
import java.util.Map;

import static com.dappunq.config.TestcontainersConfig.POSTGRES_IMAGE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Testcontainers
class ValuationServiceIntegrationTest {

    @Autowired
    private TestUtils testUtils;

    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(POSTGRES_IMAGE);

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.datasource.driver-class-name", POSTGRES::getDriverClassName);
    }

    @Autowired
    private ValuationService valuationService;

    @Autowired
    private JpaUserEntityRepository userRepository;

    @Autowired
    private TeamRepository teamRepository;

    @Autowired
    private LeagueRepository leagueRepository;

    @Autowired
    private PlayerRepository playerRepository;

    @Autowired
    private StrategyConfigRepository strategyConfigRepository;

    @Autowired
    private ValuationRepository valuationRepository;

    @Autowired
    private NormalizationRangeRepository normalizationRangeRepository;

    @Autowired
    private JdbcClient jdbcClient;

    private UserEntity user;
    private UserEntity otherUser;
    private PlayerEntity player;
    private PlayerEntity otherPlayer;

    @BeforeEach
    void setUp() {
        testUtils.cleanDatabase();
        user = userRepository.saveAndFlush(new UserEntity("valuation-user", "valuation@example.com", "hash"));
        otherUser = userRepository.saveAndFlush(new UserEntity("other-user", "other@example.com", "hash"));

        TeamEntity team = teamRepository.saveAndFlush(new TeamEntity(1L, "Team"));
        LeagueEntity league = leagueRepository.saveAndFlush(new LeagueEntity(1L, "League", "Country"));
        player = playerRepository.saveAndFlush(new PlayerEntity(
                10L, "Player", team, league, 25, 180, 75, "Defender",
                10, 900, 10, 2, 1, 0, 1.5f, 85f, 3f, 1));
        otherPlayer = playerRepository.saveAndFlush(new PlayerEntity(
                11L, "Other Player", team, league, 24, 178, 70, "Forward",
                20, 1800, 20, 4, 2, 0, 2.5f, 90f, 5f, 2));

        Map<Metric, BigDecimal> weights = new EnumMap<>(Metric.class);
        weights.put(Metric.GOALS, BigDecimal.valueOf(100));
        weights.put(Metric.ASSISTS, BigDecimal.ZERO);
        weights.put(Metric.PASS_SUCCESS_PERCENTAGE, BigDecimal.ZERO);
        weights.put(Metric.AERIALS_WON, BigDecimal.ZERO);
        weights.put(Metric.TIMES_MAN_OF_THE_MATCH, BigDecimal.ZERO);
        strategyConfigRepository.crear(new StrategyConfig(
                user.getId(), StrategyType.ESTRATEGIA_A, weights, StrategyStatus.ACTUAL, Instant.now()));
    }

    @Test
    void returnsExistingCurrentValuationWithoutCreatingAnother() {
        valuationRepository.crear(new Valuation(
                user.getId(), player.getId(), new BigDecimal("42.50"), StrategyType.ESTRATEGIA_B, Instant.now(), ExecutionType.DOMINICAL, true));

        Valuation result = valuationService.getCurrentValuation(user.getId(), player.getId());

        assertThat(result.getValorUnitario()).isEqualByComparingTo("42.50");
        assertThat(result.getUsuarioId()).isEqualTo(user.getId());
        assertThat(result.getJugadorId()).isEqualTo(player.getId());
        assertThat(result.getTipoEstrategia()).isEqualTo(StrategyType.ESTRATEGIA_B);
        assertThat(valuationRepository.findAll()).hasSize(1);
    }

    @Test
    void calculatesAndPersistsCurrentValuationWhenNoneExists() {
        Valuation result = valuationService.getCurrentValuation(user.getId(), otherPlayer.getId());

        assertThat(result.getValorUnitario()).isEqualByComparingTo("2.00");
        assertThat(result.getTipoEstrategia()).isEqualTo(StrategyType.ESTRATEGIA_A);
        assertThat(result.getTipoEjecucion()).isEqualTo(ExecutionType.MANUAL);
        assertThat(valuationRepository.findCurrentByUserAndPlayer(user.getId(), otherPlayer.getId()))
                .hasValueSatisfying(saved -> assertThat(saved.getValorUnitario()).isEqualByComparingTo("2.00"));
        assertThat(normalizationRangeRepository.findCurrentRanges()).isNotEmpty();
    }

    @Test
    void currentValuationRequiresAnExistingPlayer() {
        Long userId = user.getId();
        assertThatThrownBy(() -> valuationService.getCurrentValuation(userId, 999999L))
                .isInstanceOf(PlayerNotFoundException.class);
    }

    @Test
    void currentValuationRequiresAnExistingUser() {
        Long playerId = player.getId();
        assertThatThrownBy(() -> valuationService.getCurrentValuation(999999L, playerId))
                .isInstanceOf(UserNotFoundException.class);
    }

    @Test
    void currentValuationRequiresAnActiveStrategy() {
        Long userId = otherUser.getId();
        Long playerId = player.getId();
        assertThatThrownBy(() -> valuationService.getCurrentValuation(userId, playerId))
                .isInstanceOf(ValuationDomainException.class)
                .hasMessageContaining("No strategy config found");
    }

    @Test
    void returnsTheValuationClosestToTheRequestedDate() {
        Valuation older = new Valuation(
                user.getId(), player.getId(), new BigDecimal("10.00"), StrategyType.ESTRATEGIA_A, Instant.now(), ExecutionType.MANUAL, false);
        Valuation olderSaved = valuationRepository.crear(older);
        Valuation newer = valuationRepository.actualizar(new Valuation(olderSaved.getId(),
                user.getId(), player.getId(), new BigDecimal("20.00"), StrategyType.ESTRATEGIA_B, Instant.now(), ExecutionType.DOMINICAL, true));
        setExecutionTime(olderSaved, Instant.parse("2025-01-01T00:00:00Z"));
        setExecutionTime(newer, Instant.parse("2025-01-08T00:00:00Z"));

        Valuation result = valuationService.getClosestValuation(
                user.getId(), player.getId(), Instant.parse("2025-01-02T00:00:00Z"));

        assertThat(result.getValorUnitario()).isEqualByComparingTo("10.00");
        assertThat(result.getTipoEstrategia()).isEqualTo(StrategyType.ESTRATEGIA_A);
    }

    @Test
    void closestValuationThrowsWhenNoMatchingRecordsExist() {
        Long userId = user.getId();
        Long playerId = player.getId();
        Instant now = Instant.now();

        assertThatThrownBy(() -> valuationService.getClosestValuation(
                userId, playerId, now))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("No closest valuation found");
    }

    @Test
    void returnsPlayerValuationsNewestFirstAndAnEmptyListWhenNoneMatch() {
        Valuation older = new Valuation(
                user.getId(), player.getId(), new BigDecimal("10.00"), StrategyType.ESTRATEGIA_A, Instant.now(), ExecutionType.MANUAL, true);
        older.marcarComoNoActual();
        Valuation olderSaved = valuationRepository.crear(older);
        Valuation newer = valuationRepository.actualizar(new Valuation(olderSaved.getId(),
                user.getId(), player.getId(), new BigDecimal("20.00"), StrategyType.ESTRATEGIA_B, Instant.now(), ExecutionType.DOMINICAL, true));
        valuationRepository.crear(new Valuation(
                otherUser.getId(), player.getId(), new BigDecimal("99.00"), StrategyType.ESTRATEGIA_A, Instant.now(), ExecutionType.MANUAL, true));
        valuationRepository.crear(new Valuation(
                user.getId(), otherPlayer.getId(), new BigDecimal("88.00"), StrategyType.ESTRATEGIA_A, Instant.now(), ExecutionType.MANUAL, false));
        setExecutionTime(olderSaved, Instant.parse("2025-01-01T00:00:00Z"));
        setExecutionTime(newer, Instant.parse("2025-01-08T00:00:00Z"));

        assertThat(valuationService.getAllValuationsForPlayer(user.getId(), player.getId()))
                .extracting(Valuation::getValorUnitario)
                .containsExactly(new BigDecimal("20.00"), new BigDecimal("10.00"));
        assertThat(valuationService.getAllValuationsForPlayer(user.getId(), 999999L)).isEmpty();
    }

    private void setExecutionTime(Valuation valuation, Instant executionTime) {
        jdbcClient.sql("UPDATE valuaciones SET ejecutado_en = :executionTime WHERE id = :id")
            .param("executionTime", Timestamp.from(executionTime))
            .param("id", valuation.getId())
            .update();
    }
}
