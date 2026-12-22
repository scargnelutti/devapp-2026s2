package com.dappunq.integration;

import com.dappunq.TestUtils;
import com.dappunq.model.valuation.StrategyStatus;
import com.dappunq.persistence.JpaUserEntityRepository;
import com.dappunq.persistence.StrategyConfigRepository;
import com.dappunq.service.SuperuserInitializationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static com.dappunq.config.TestcontainersConfig.POSTGRES_IMAGE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = "app.superuser.initialization.enabled=false")
@Testcontainers
class SuperuserInitializationIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>(POSTGRES_IMAGE);

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.datasource.driver-class-name", postgres::getDriverClassName);
    }

    @Autowired
    private TestUtils testUtils;

    @Autowired
    private SuperuserInitializationService initializationService;

    @Autowired
    private JpaUserEntityRepository userRepository;

    @Autowired
    private StrategyConfigRepository strategyRepository;

    @BeforeEach
    void setUp() {
        testUtils.cleanDatabase();
    }

    @Test
    void repeatedInitializationCreatesOnlyOneActiveStrategyFromCleanDatabase() {
        assertTrue(userRepository.findByNombreIgnoreCase("superuser").isEmpty());

        initializationService.initializeSuperuser();
        initializationService.initializeSuperuser();

        Long superuserId = userRepository.findByNombreIgnoreCase("superuser").orElseThrow().getId();
        assertEquals(1, strategyRepository.findAllByUserId(superuserId).stream()
                .filter(strategy -> strategy.getEstado() == StrategyStatus.ACTUAL)
                .count());
    }
}
