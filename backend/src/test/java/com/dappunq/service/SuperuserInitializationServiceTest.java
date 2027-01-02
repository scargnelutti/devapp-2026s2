package com.dappunq.service;

import com.dappunq.model.User;
import com.dappunq.model.order.SaldoCreditos;
import com.dappunq.model.valuation.*;
import com.dappunq.persistence.StrategyConfigRepository;
import com.dappunq.persistence.UserRepository;
import com.dappunq.persistence.ValuationPersistenceMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SuperuserInitializationServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private StrategyConfigRepository strategyConfigRepository;

    @Mock
    private HoldingsValuationService holdingsValuationService;

    @Mock
    private InitialHoldingsService initialHoldingsService;

    @Mock
    private PasswordEncoder passwordEncoder;


    private final ValuationPersistenceMapper mapper = new ValuationPersistenceMapper();
    private SuperuserInitializationService suService;
    private User superuser;

    @BeforeEach
    void setUp() {
        suService = new SuperuserInitializationService(userRepository, strategyConfigRepository, mapper, passwordEncoder, holdingsValuationService, null);
        superuser = new User(999L, "superuser", "superuser@example.com", "hash999", mock(SaldoCreditos.class));
    }

    @Test
    void superuserInitializationServiceCreaSuperusuarioYEstrategiaAConPesosCorrectos() {
        when(strategyConfigRepository.findFirstByUserIdAndEstado(999L, StrategyStatus.ACTUAL)).thenReturn(Optional.empty());
        when(strategyConfigRepository.crear(any(StrategyConfig.class))).thenAnswer(inv -> inv.getArgument(0));

        StrategyConfig config = suService.initializeSuperuserStrategy(superuser);

        assertNotNull(config);
        assertEquals(StrategyType.ESTRATEGIA_A, config.tipoEstrategia());
        assertEquals(StrategyStatus.ACTUAL, config.status());

        Map<Metric, BigDecimal> weights = config.weights();
        assertEquals(BigDecimal.valueOf(30), weights.get(Metric.GOALS));
        assertEquals(BigDecimal.valueOf(25), weights.get(Metric.ASSISTS));
        assertEquals(BigDecimal.valueOf(15), weights.get(Metric.PASS_SUCCESS_PERCENTAGE));
        assertEquals(BigDecimal.valueOf(15), weights.get(Metric.AERIALS_WON));
        assertEquals(BigDecimal.valueOf(15), weights.get(Metric.TIMES_MAN_OF_THE_MATCH));
    }

    @Test
    void initializeSuperuserEjecutaTenenciasEstrategiaYValuacionEnOrden() {
        when(userRepository.findByNombreIgnoreCase("superuser")).thenReturn(Optional.of(superuser));
        when(initialHoldingsService.thereAreNoHoldings()).thenReturn(true);
        when(strategyConfigRepository.findFirstByUserIdAndEstado(999L, StrategyStatus.ACTUAL))
                .thenReturn(Optional.empty());
        when(strategyConfigRepository.crear(any(StrategyConfig.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        suService = new SuperuserInitializationService(userRepository, strategyConfigRepository,
                mapper, passwordEncoder, holdingsValuationService, initialHoldingsService);

        suService.initializeSuperuser();

        var order = inOrder(initialHoldingsService, strategyConfigRepository, holdingsValuationService);
        order.verify(initialHoldingsService).thereAreNoHoldings();
        order.verify(initialHoldingsService).initializeHoldingsForAllPlayers(superuser);
        order.verify(strategyConfigRepository).crear(any(StrategyConfig.class));
        order.verify(holdingsValuationService).revalue(eq(999L),
                any(StrategyConfig.class),
                eq(ExecutionType.MANUAL));
    }

    @Test
    void initializeSuperuserNoInicializaCuandoYaExistenTenencias() {
        when(userRepository.findByNombreIgnoreCase("superuser")).thenReturn(Optional.of(superuser));
        when(initialHoldingsService.thereAreNoHoldings()).thenReturn(false);
        suService = new SuperuserInitializationService(userRepository, strategyConfigRepository,
                mapper, passwordEncoder, holdingsValuationService, initialHoldingsService);

        suService.initializeSuperuser();

        verify(initialHoldingsService, never()).initializeHoldingsForAllPlayers(any());
        verify(strategyConfigRepository, never()).findFirstByUserIdAndEstado(any(), any());
        verify(holdingsValuationService, never()).revalue(any(), any(), any());
        verify(strategyConfigRepository, never()).crear(any());
    }
}
