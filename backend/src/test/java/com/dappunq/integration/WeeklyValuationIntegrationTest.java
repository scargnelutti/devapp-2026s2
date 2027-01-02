package com.dappunq.integration;

import com.dappunq.TestUtils;
import com.dappunq.model.valuation.*;
import com.dappunq.persistence.*;
import com.dappunq.persistence.entities.LeagueEntity;
import com.dappunq.persistence.entities.PlayerEntity;
import com.dappunq.persistence.entities.TeamEntity;
import com.dappunq.persistence.entities.UserEntity;
import com.dappunq.service.ScrapingService;
import com.dappunq.service.WeeklyValuationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static com.dappunq.config.TestcontainersConfig.POSTGRES_IMAGE;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doNothing;

@SpringBootTest
@Testcontainers
class WeeklyValuationIntegrationTest {

    @Autowired
    private TestUtils testUtils;

    @Container

    static PostgreSQLContainer postgres = new PostgreSQLContainer(POSTGRES_IMAGE);

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.datasource.driver-class-name", postgres::getDriverClassName);
    }

    @MockitoBean
    private ScrapingService scrapingService;

    @Autowired
    private WeeklyValuationService weeklyValuationService;

    @Autowired
    private JpaUserEntityRepository userRepository;

    @Autowired
    private StrategyConfigRepository strategyConfigRepository;

    @Autowired
    private PlayerRepository playerRepository;

    @Autowired
    private TeamRepository teamRepository;

    @Autowired
    private LeagueRepository leagueRepository;

    @Autowired
    private HoldingRepository holdingRepository;

    @Autowired
    private ValuationRepository valuationRepository;

    private UserEntity user1;
    private UserEntity user2;
    private UserEntity userWithoutStrategy;

    @BeforeEach
    void setUp() {
        testUtils.cleanDatabase();

        doNothing().when(scrapingService).scrape(anyInt());

        user1 = userRepository.save(new UserEntity("user1", "user1@example.com", "hash1"));
        user2 = userRepository.save(new UserEntity("user2", "user2@example.com", "hash2"));
        userWithoutStrategy = userRepository.save(new UserEntity("user_no_strat", "user-no-strat@example.com", "hash3"));

        TeamEntity team = teamRepository.save(new TeamEntity(1L, "Team A"));
        LeagueEntity league = leagueRepository.save(new LeagueEntity(1L, "League A", "Region A"));
        PlayerEntity player = playerRepository.save(new PlayerEntity(10L, "Player 1", team, league, 25, 180, 75, "Defender", 10, 900, 2, 1, 0, 0, 1.5f, 85f, 3f, 1));
        playerRepository.save(new PlayerEntity(11L, "Player 2", team, league, 0, 180, 75, "Forward", 0, 100, 0, 0, 0, 0, 0f, 50f, 1f, 0));

        Map<Metric, BigDecimal> weightsA = new EnumMap<>(Metric.class);
        weightsA.put(Metric.GOALS, BigDecimal.valueOf(30));
        weightsA.put(Metric.ASSISTS, BigDecimal.valueOf(25));
        weightsA.put(Metric.PASS_SUCCESS_PERCENTAGE, BigDecimal.valueOf(15));
        weightsA.put(Metric.AERIALS_WON, BigDecimal.valueOf(15));
        weightsA.put(Metric.TIMES_MAN_OF_THE_MATCH, BigDecimal.valueOf(15));

        Map<Metric, BigDecimal> weightsB = new EnumMap<>(Metric.class);
        weightsB.put(Metric.PASS_SUCCESS_PERCENTAGE, BigDecimal.valueOf(35));
        weightsB.put(Metric.AERIALS_WON, BigDecimal.valueOf(20));
        weightsB.put(Metric.MINUTES_PLAYED, BigDecimal.valueOf(20));
        weightsB.put(Metric.APPEARANCES, BigDecimal.valueOf(20));

        // User 1 tiene Estrategia A ACTUAL
        strategyConfigRepository.crear(new StrategyConfig(user1.getId(), StrategyType.ESTRATEGIA_A, weightsA, StrategyStatus.ACTUAL, Instant.now()));

        // User 2 tiene Estrategia A ACTUAL y Estrategia B PENDIENTE
        strategyConfigRepository.crear(new StrategyConfig(user2.getId(), StrategyType.ESTRATEGIA_A, weightsA, StrategyStatus.ACTUAL, Instant.now()));
        strategyConfigRepository.crear(new StrategyConfig(user2.getId(), StrategyType.ESTRATEGIA_B, weightsB, StrategyStatus.PENDIENTE, Instant.now()));

        // Holdings
        holdingRepository.crear(new Holding(user1.getId(), player.getId(), 100, null, 0));
        holdingRepository.crear(new Holding(user2.getId(), player.getId(), 100, null, 0));
        holdingRepository.crear(new Holding(userWithoutStrategy.getId(), player.getId(), 100, null, 0));

        // Valuation
        valuationRepository.crear(new Valuation(user1.getId(), player.getId(), BigDecimal.ONE,
            StrategyType.ESTRATEGIA_A, Instant.now(), null, true));
        valuationRepository.crear(new Valuation(user2.getId(), player.getId(), BigDecimal.ONE,
            StrategyType.ESTRATEGIA_B, Instant.now(), null, true));
    }

    @Test
    void ejecucionValuacionSemanalAplicaPendientesCreaSnapshotsYEsIdempotente() {
        RecalculationSummary firstResult = weeklyValuationService.execute(ExecutionType.DOMINICAL);
        assertEquals("COMPLETED", firstResult.status());
        assertEquals(2, firstResult.recalculatedHoldings());
        BigDecimal firstUserValue = holdingRepository.findByUserId(user1.getId()).getFirst().getValorUnitario();
        assertTrue(firstUserValue.compareTo(BigDecimal.ZERO) > 0);

        // Verificar que user2 ahora tiene Estrategia B como ACTUAL y 0 PENDIENTE
        StrategyConfig user2Current = strategyConfigRepository.findFirstByUserIdAndEstado(user2.getId(), StrategyStatus.ACTUAL).orElseThrow();
        assertEquals(StrategyType.ESTRATEGIA_B, user2Current.tipoEstrategia());
        assertTrue(strategyConfigRepository.findFirstByUserIdAndEstado(user2.getId(), StrategyStatus.PENDIENTE).isEmpty());

        // Verificar historial
        List<Valuation> historyUser1 = valuationRepository.findHistoricalByUser(user1.getId());
        assertEquals(1, historyUser1.size());
        assertEquals(StrategyType.ESTRATEGIA_A, historyUser1.getFirst().getTipoEstrategia());
        assertNotNull(historyUser1.getFirst().getValorUnitario());

        List<Valuation> historyUser2 = valuationRepository.findHistoricalByUser(user2.getId());
        assertEquals(1, historyUser2.size());
        assertEquals(StrategyType.ESTRATEGIA_B, historyUser2.getFirst().getTipoEstrategia());

        // User sin estrategia no debe tener historial
        List<Valuation> historyNoStrat = valuationRepository.findHistoricalByUser(userWithoutStrategy.getId());
        assertEquals(0, historyNoStrat.size());

        // Idempotencia: reejecutar en la misma ventana no debe duplicar historial ni valuaciones
        RecalculationSummary secondResult = weeklyValuationService.execute(ExecutionType.DOMINICAL);
        assertEquals("COMPLETED", secondResult.status());
        BigDecimal secondUserValue = holdingRepository.findByUserId(user1.getId()).getFirst().getValorUnitario();
        assertTrue(secondUserValue.compareTo(firstUserValue) > 0);

        List<Valuation> totalHistory = valuationRepository.findAllHistorical();
        assertEquals(4, totalHistory.size());

        List<Valuation> totalValuations = valuationRepository.findAllCurrent();
        assertEquals(2, totalValuations.size());
    }
}
