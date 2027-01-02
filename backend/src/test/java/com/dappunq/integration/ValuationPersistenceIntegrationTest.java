package com.dappunq.integration;

import com.dappunq.TestUtils;
import com.dappunq.model.valuation.Holding;
import com.dappunq.persistence.*;
import com.dappunq.persistence.entities.LeagueEntity;
import com.dappunq.persistence.entities.PlayerEntity;
import com.dappunq.persistence.entities.TeamEntity;
import com.dappunq.persistence.entities.UserEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;

import static com.dappunq.config.TestcontainersConfig.POSTGRES_IMAGE;
import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@Testcontainers
class ValuationPersistenceIntegrationTest {
    @Container
    static PostgreSQLContainer postgres = new PostgreSQLContainer(POSTGRES_IMAGE);

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.datasource.driver-class-name", postgres::getDriverClassName);
    }

    @Autowired HoldingRepository holdingRepository;
    @Autowired JpaUserEntityRepository userRepository;
    @Autowired PlayerRepository playerRepository;
    @Autowired TeamRepository teamRepository;
    @Autowired LeagueRepository leagueRepository;
    @Autowired TestUtils testUtils;

    @BeforeEach
    void setUp() {
        testUtils.cleanDatabase();
    }

    @Test
    void persisteElValorAcumuladoYLoConservaEntreValuaciones() {
        UserEntity user = userRepository.save(new UserEntity("valuation-user", "valuation@example.com", "hash"));
        TeamEntity team = teamRepository.save(new TeamEntity(1L, "Team"));
        LeagueEntity league = leagueRepository.save(new LeagueEntity(1L, "League", "Region"));
        PlayerEntity player = playerRepository.save(new PlayerEntity(1L, "Player", team, league, 1, 180,
                75, "Forward", 1, 100, 1, 1, 0, 0, 0f, 50f, 1f, 0));
        Holding holding = holdingRepository.crear(new Holding(user.getId(), player.getId(), 100, null, 0));

        holding.valuate(BigDecimal.valueOf(1.25));
        holdingRepository.actualizar(holding);
        holding.valuate(holding.getValorUnitario().add(BigDecimal.valueOf(2)));
        holdingRepository.actualizar(holding);

        Holding persisted = holdingRepository.findById(holding.getId()).orElseThrow();
        assertEquals(BigDecimal.valueOf(3.25).setScale(2), persisted.getValorUnitario());
        assertEquals(BigDecimal.valueOf(325.00).setScale(2), persisted.getValorTotal());
    }
}
