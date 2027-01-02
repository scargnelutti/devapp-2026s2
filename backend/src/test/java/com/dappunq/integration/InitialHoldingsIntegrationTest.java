package com.dappunq.integration;

import com.dappunq.TestUtils;
import com.dappunq.model.valuation.Holding;
import com.dappunq.model.valuation.ValuationDomainException;
import com.dappunq.persistence.*;
import com.dappunq.persistence.entities.LeagueEntity;
import com.dappunq.persistence.entities.PlayerEntity;
import com.dappunq.persistence.entities.TeamEntity;
import com.dappunq.persistence.entities.UserEntity;
import com.dappunq.service.SuperuserInitializationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;

import static com.dappunq.config.TestcontainersConfig.POSTGRES_IMAGE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@Testcontainers
class InitialHoldingsIntegrationTest {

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

    @Autowired
    private HoldingRepository holdingRepository;

    @Autowired
    private JpaUserEntityRepository userRepository;

    @Autowired
    private PlayerRepository playerRepository;

    @Autowired
    private TeamRepository teamRepository;

    @Autowired
    private LeagueRepository leagueRepository;

    @Autowired
    private JpaStrategyConfigRepository jpaStrategyConfigRepository;

    @Autowired
    private ValuationRepository valuationRepository;

    @Autowired
    private SuperuserInitializationService superuserInitializationService;

    private UserEntity user;
    private PlayerEntity player;

    @BeforeEach
    void setUp() {
        testUtils.cleanDatabase();

        user = userRepository.save(new UserEntity("test_user_holding", "holdings@example.com", "pass"));
        TeamEntity team = teamRepository.save(new TeamEntity(1L, "Team Test"));
        LeagueEntity league = leagueRepository.save(new LeagueEntity(1L, "League Test", "Region Test"));
        player = playerRepository.save(new PlayerEntity(1L, "Player Test", team, league, 22, 175, 70, "Midfielder", 5, 400, 1, 1, 0, 0, 1.2f, 82f, 1.5f, 0));
    }

    @Test
    void unicidadUsuarioJugadorImpideDuplicados() {
        holdingRepository.crear(new Holding(user.getId(), player.getId(), 100, null, 0));

        Holding duplicateHolding = new Holding(user.getId(), player.getId(), 100, null, 0);
        assertThrows(DataIntegrityViolationException.class, () -> holdingRepository.crear(duplicateHolding));
    }

    @Test
    void formulaValorTotalMultiplicaTokensPorValorUnitarioConDosDecimales() {
        Holding holding = new Holding(user.getId(), player.getId(), 100, null, 0);
        holding.valuate(BigDecimal.valueOf(12.3456));
        Holding saved = holdingRepository.crear(holding);

        assertEquals(new BigDecimal("12.35"), saved.getValorUnitario());
        assertEquals(new BigDecimal("1235.00"), saved.getValorTotal());
    }

    @Test
    void tokensNegativosLanzaExcepcionDeDominio() {
        assertThrows(ValuationDomainException.class, () -> new Holding(user.getId(), player.getId(), -10, null, 0));
    }

    @Test
    void inicializacionSuperusuarioCreaEstrategiaTenenciaYValuacion() {
        superuserInitializationService.initializeSuperuser();

        UserEntity superuser = userRepository.findByNombreIgnoreCase("superuser").orElseThrow();
        assertEquals(1, jpaStrategyConfigRepository.findAll().size());
        Holding holding = holdingRepository.findByUserIdAndPlayerId(superuser.getId(), player.getId())
                .orElseThrow();
        assertEquals(100, holding.getTokens());
        assertEquals(2, holding.getValorUnitario().scale());
        assertEquals(1, valuationRepository.findAll().stream()
                .filter(v -> v.getUsuarioId().equals(superuser.getId()))
                .count());
    }
}
