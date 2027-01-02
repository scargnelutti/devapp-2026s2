package com.dappunq.service;

import com.dappunq.model.User;
import com.dappunq.model.order.EstadoOrden;
import com.dappunq.model.order.Orden;
import com.dappunq.model.order.SaldoCreditos;
import com.dappunq.model.order.TipoOperacionOrden;
import com.dappunq.model.valuation.*;
import com.dappunq.persistence.*;
import com.dappunq.persistence.entities.LeagueEntity;
import com.dappunq.persistence.entities.MetricNormalizationEntity;
import com.dappunq.persistence.entities.PlayerEntity;
import com.dappunq.persistence.entities.TeamEntity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class HoldingsValuationServiceTest {

    @Mock
    HoldingRepository holdings;

    @Mock
    ValuationRepository valuationRepository;

    @Mock
    PlayerRepository players;

    @Mock
    NormalizationRangeRepository normalizationRangeRepository;

    @Mock
    UserRepository userRepository;

    private final ValuationPersistenceMapper mapper = new ValuationPersistenceMapper();

    @Test
    void revalueAcumulaSobreValorUnitarioPersistidoYRegistraHistorial() {
        User user = new User(1L, "user", "user@example.com", "hash", mock(SaldoCreditos.class));
        TeamEntity team = new TeamEntity(1L, "Team");
        LeagueEntity league = new LeagueEntity(1L, "League", "Region");
        PlayerEntity player = new PlayerEntity(1L, "Player", team, league, 10, 180, 75,
                "Forward", 0, 100, 0, 0, 0, 0, 0f, 50f, 1f, 0);
        player.setId(1L);
        Holding holding = new Holding(user.getId(), player.getId(), 100, BigDecimal.valueOf(3), 0);
        StrategyConfig config = new StrategyConfig(user.getId(), StrategyType.ESTRATEGIA_A,
                Map.of(Metric.GOALS, BigDecimal.valueOf(30), Metric.ASSISTS, BigDecimal.valueOf(25),
                        Metric.PASS_SUCCESS_PERCENTAGE, BigDecimal.valueOf(15), Metric.AERIALS_WON, BigDecimal.valueOf(15),
                        Metric.TIMES_MAN_OF_THE_MATCH, BigDecimal.valueOf(15)),
                StrategyStatus.ACTUAL, Instant.now());
        when(holdings.findByUserId(1L)).thenReturn(List.of(holding));

        when(normalizationRangeRepository.findCurrentRanges()).thenReturn(List.of(
                new MetricNormalizationEntity(Metric.GOALS, BigDecimal.ZERO, BigDecimal.ZERO, Instant.now()),
                new MetricNormalizationEntity(Metric.ASSISTS, BigDecimal.ZERO, BigDecimal.ZERO, Instant.now()),
                new MetricNormalizationEntity(Metric.PASS_SUCCESS_PERCENTAGE, BigDecimal.valueOf(50), BigDecimal.valueOf(50), Instant.now()),
                new MetricNormalizationEntity(Metric.AERIALS_WON, BigDecimal.ONE, BigDecimal.ONE, Instant.now()),
                new MetricNormalizationEntity(Metric.TIMES_MAN_OF_THE_MATCH, BigDecimal.ZERO, BigDecimal.ZERO, Instant.now())
        ));

        when(players.findById(1L)).thenReturn(Optional.of(player));
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        int count = new HoldingsValuationService(holdings, valuationRepository, players, mapper,
                        normalizationRangeRepository, userRepository)
                .revalue(1L, config, ExecutionType.MANUAL);

        assertEquals(1, count);
        assertEquals(BigDecimal.valueOf(3.00).setScale(2), holding.getValorUnitario());
        verify(holdings).actualizar(holding);
        verify(valuationRepository).crear(any(Valuation.class));
    }

    @Test
    void gananciasPerdidasPorJugadorCalculaGananciaConDosCompras() {
        HoldingsValuationService service = service();
        List<Holding> tenencias = List.of(
                new Holding(1L, 10L, 15, BigDecimal.valueOf(130), 0));
        List<Orden> ordenes = List.of(
                compraEjecutada(1L, 10L, 1L, 10, 100, 1_000,
                        Instant.parse("2026-01-01T10:00:00Z")),
                compraEjecutada(2L, 10L, 1L, 5, 120, 600,
                        Instant.parse("2026-01-02T10:00:00Z")));

        Map<Long, BigDecimal> resultado =
                service.gananciasPerdidasPorJugador(1L, tenencias, ordenes);

        assertEquals(BigDecimal.valueOf(350).setScale(2), resultado.get(10L));
    }

    @Test
    void gananciasPerdidasPorJugadorCalculaPerdidaCuandoBajaLaValuacion() {
        HoldingsValuationService service = service();
        List<Holding> tenencias = List.of(
                new Holding(1L, 10L, 10, BigDecimal.valueOf(80), 0));
        List<Orden> ordenes = List.of(
                compraEjecutada(1L, 10L, 1L, 10, 100, 1_000,
                        Instant.parse("2026-01-01T10:00:00Z")));

        Map<Long, BigDecimal> resultado =
                service.gananciasPerdidasPorJugador(1L, tenencias, ordenes);

        assertEquals(BigDecimal.valueOf(-200).setScale(2), resultado.get(10L));
    }

    @Test
    void gananciasPerdidasPorJugadorIncluyeVentasParcialesConCostoPromedioPonderado() {
        HoldingsValuationService service = service();
        List<Holding> tenencias = List.of(
                new Holding(1L, 10L, 6, BigDecimal.valueOf(130), 0));
        List<Orden> ordenes = List.of(
                ventaEjecutada(2L, 10L, 1L, 4, 150, 600,
                        Instant.parse("2026-01-02T10:00:00Z")),
                compraEjecutada(1L, 10L, 1L, 10, 100, 1_000,
                        Instant.parse("2026-01-01T10:00:00Z")));

        Map<Long, BigDecimal> resultado =
                service.gananciasPerdidasPorJugador(1L, tenencias, ordenes);

        assertEquals(BigDecimal.valueOf(380).setScale(2), resultado.get(10L));
    }

    @Test
    void gananciasPerdidasPorJugadorNoIncluyeJugadorSinTokensLuegoDeVenderTodo() {
        HoldingsValuationService service = service();
        List<Holding> tenencias = List.of(
                new Holding(1L, 10L, 0, BigDecimal.valueOf(130), 0));
        List<Orden> ordenes = List.of(
                compraEjecutada(1L, 10L, 1L, 10, 100, 1_000,
                        Instant.parse("2026-01-01T10:00:00Z")),
                ventaEjecutada(2L, 10L, 1L, 10, 120, 1_200,
                        Instant.parse("2026-01-02T10:00:00Z")));

        Map<Long, BigDecimal> resultado =
                service.gananciasPerdidasPorJugador(1L, tenencias, ordenes);

        assertEquals(Map.of(), resultado);
    }

    @Test
    void gananciasPerdidasPorJugadorLanzaExcepcionSiLaCantidadNoCoincideConLaTenencia() {
        HoldingsValuationService service = service();
        List<Holding> tenencias = List.of(
                new Holding(1L, 10L, 9, BigDecimal.valueOf(100), 0));
        List<Orden> ordenes = List.of(
                compraEjecutada(1L, 10L, 1L, 10, 100, 1_000,
                        Instant.parse("2026-01-01T10:00:00Z")));

        assertThrows(IllegalStateException.class,
                () -> service.gananciasPerdidasPorJugador(1L, tenencias, ordenes));
    }

    @Test
    void gananciasPerdidasPorJugadorLanzaExcepcionSiUnaVentaSuperaLaPosicion() {
        HoldingsValuationService service = service();
        List<Holding> tenencias = List.of(
                new Holding(1L, 10L, 0, BigDecimal.valueOf(100), 0));
        List<Orden> ordenes = List.of(
                compraEjecutada(1L, 10L, 1L, 5, 100, 500,
                        Instant.parse("2026-01-01T10:00:00Z")),
                ventaEjecutada(2L, 10L, 1L, 6, 120, 720,
                        Instant.parse("2026-01-02T10:00:00Z")));

        assertThrows(IllegalStateException.class,
                () -> service.gananciasPerdidasPorJugador(1L, tenencias, ordenes));
    }

    private HoldingsValuationService service() {
        return new HoldingsValuationService(holdings, valuationRepository, players, mapper,
                normalizationRangeRepository, userRepository);
    }

    private Orden compraEjecutada(Long id, Long jugadorId, Long usuarioId, int cantidad,
                                  int precioUnitario, int precioLiquidado, Instant fecha) {
        return Orden.rehidratar(id, usuarioId, TipoOperacionOrden.COMPRA, jugadorId, cantidad,
                BigDecimal.valueOf(precioUnitario), BigDecimal.ZERO, EstadoOrden.EJECUTADA,
                fecha, fecha, null, BigDecimal.valueOf(precioLiquidado), usuarioId, 2L);
    }

    private Orden ventaEjecutada(Long id, Long jugadorId, Long usuarioId, int cantidad,
                                 int precioUnitario, int precioLiquidado, Instant fecha) {
        return Orden.rehidratar(id, usuarioId, TipoOperacionOrden.VENTA, jugadorId, cantidad,
                BigDecimal.valueOf(precioUnitario), BigDecimal.ZERO, EstadoOrden.EJECUTADA,
                fecha, fecha, null, BigDecimal.valueOf(precioLiquidado), 2L, usuarioId);
    }

}
