package com.dappunq.integration;

import com.dappunq.TestUtils;
import com.dappunq.adapter.RankingRepositoryAdapter;
import com.dappunq.model.ranking.RankingFiltros;
import com.dappunq.model.valuation.*;
import com.dappunq.persistence.*;
import com.dappunq.persistence.entities.LeagueEntity;
import com.dappunq.persistence.entities.PlayerEntity;
import com.dappunq.persistence.entities.TeamEntity;
import com.dappunq.persistence.entities.UserEntity;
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
import java.time.Instant;
import java.util.EnumMap;
import java.util.Map;

import static com.dappunq.config.TestcontainersConfig.POSTGRES_IMAGE;
import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@Testcontainers
class RankingRepositoryAdapterIntegrationTest {
    @Container
    static PostgreSQLContainer postgres = new PostgreSQLContainer(POSTGRES_IMAGE);

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.datasource.driver-class-name", postgres::getDriverClassName);
    }

    @Autowired JpaUserEntityRepository users;
    @Autowired LeagueRepository leagues;
    @Autowired TeamRepository teams;
    @Autowired PlayerRepository players;
    @Autowired HoldingRepository holdings;
    @Autowired ValuationRepository valuations;
    @Autowired StrategyConfigRepository configurations;
    @Autowired JdbcClient jdbcClient;
    @Autowired TestUtils testUtils;

    @BeforeEach
    void setUp() {
        testUtils.cleanDatabase();
    }

    @Test
    void consolidaVigentesAplicaFallbackFiltraYPagina() {
        var superusuario = users.findByNombreIgnoreCase("superuser")
            .orElseGet(() -> users.save(new UserEntity("superuser", "ranking-superuser@example.com", "hash")));
        var inversor = users.findByNombreIgnoreCase("ranking-inversor")
            .orElseGet(() -> users.save(new UserEntity("ranking-inversor", "ranking-inversor@example.com", "hash")));
        var inversorB = users.findByNombreIgnoreCase("ranking-inversor-b")
            .orElseGet(() -> users.save(new UserEntity("ranking-inversor-b", "ranking-inversor-b@example.com", "hash")));
        var liga = leagues.findByExternalId(2L)
            .orElseGet(() -> leagues.save(new LeagueEntity(2L, "Premier League", "Inglaterra")));
        var equipo = teams.findByExternalId(10L)
            .orElseGet(() -> teams.save(new TeamEntity(10L, "Arsenal")));
        var jugador = players.findByExternalId(700L)
            .orElseGet(() -> players.save(new PlayerEntity(700L, "Jugador Ranking", equipo, liga, 25, 180,
                75, "Forward", 10, 800, 5, 2, 1, 0, 2f, 80f, 3f, 1)));

        holdings.crear(new Holding(superusuario.getId(), jugador.getId(), 10, BigDecimal.valueOf(8.50), 0));
        holdings.crear(new Holding(inversor.getId(), jugador.getId(), 25, null, 0));


        Map<Metric, BigDecimal> weightsA = createWeightsA();
        Map<Metric, BigDecimal> weightsB = createWeightsB();
        configurations.crear(new StrategyConfig(inversor.getId(), StrategyType.ESTRATEGIA_A,
            weightsA, StrategyStatus.ACTUAL, Instant.now()));
        configurations.crear(new StrategyConfig(inversorB.getId(), StrategyType.ESTRATEGIA_B,
            weightsB, StrategyStatus.ACTUAL, Instant.now()));
        valuations.crear(new Valuation(inversor.getId(), jugador.getId(), BigDecimal.valueOf(12.50),
            StrategyType.ESTRATEGIA_A, Instant.now(), ExecutionType.MANUAL, false));
        valuations.crear(new Valuation(inversorB.getId(), jugador.getId(), BigDecimal.valueOf(11.00),
            StrategyType.ESTRATEGIA_B, Instant.now(), ExecutionType.MANUAL, false));

        var adapter = new RankingRepositoryAdapter(jdbcClient);
        var pagina = adapter.buscar(new RankingFiltros("Premier League", "Arsenal", "Forward", 1, 20));

        assertEquals(1, pagina.total());
        assertEquals(1, pagina.items().size());
        assertEquals("ESTRATEGIA_A", pagina.items().getFirst().origen());
        assertEquals(0, BigDecimal.valueOf(12.50).compareTo(pagina.items().getFirst().valorRepresentativo()));

        var vacia = adapter.buscar(new RankingFiltros("No Existe", null, null, 1, 20));
        assertEquals(0, vacia.total());
        assertEquals(0, vacia.items().size());
    }

    private Map<Metric, BigDecimal> createWeightsA() {
        Map<Metric, BigDecimal> weightsA = new EnumMap<>(Metric.class);
        weightsA.put(Metric.GOALS, BigDecimal.valueOf(30));
        weightsA.put(Metric.ASSISTS, BigDecimal.valueOf(25));
        weightsA.put(Metric.PASS_SUCCESS_PERCENTAGE, BigDecimal.valueOf(15));
        weightsA.put(Metric.AERIALS_WON, BigDecimal.valueOf(15));
        weightsA.put(Metric.TIMES_MAN_OF_THE_MATCH, BigDecimal.valueOf(15));
        return weightsA;
    }

    private Map<Metric, BigDecimal> createWeightsB() {
        Map<Metric, BigDecimal> weightsB = new EnumMap<>(Metric.class);
        weightsB.put(Metric.PASS_SUCCESS_PERCENTAGE, BigDecimal.valueOf(35));
        weightsB.put(Metric.AERIALS_WON, BigDecimal.valueOf(20));
        weightsB.put(Metric.MINUTES_PLAYED, BigDecimal.valueOf(20));
        weightsB.put(Metric.APPEARANCES, BigDecimal.valueOf(20));
        return weightsB;
    }
}
