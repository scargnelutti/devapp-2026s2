package com.dappunq.service.order;

import com.dappunq.model.order.Orden;
import com.dappunq.model.order.SaldoCreditos;
import com.dappunq.model.order.TenenciaTokens;
import com.dappunq.model.order.TipoOperacionOrden;
import com.dappunq.model.order.exception.CodigoErrorOrden;
import com.dappunq.model.order.exception.OrdenException;
import com.dappunq.model.valuation.*;
import com.dappunq.persistence.*;
import com.dappunq.persistence.entities.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.Map;

@Service
public class OrderAssetService {
    private final JpaUserEntityRepository users;
    private final PlayerRepository players;
    private final HoldingRepository holdings;
    private final StrategyConfigRepository strategies;
    private final ValuationPersistenceMapper valuationMapper;
    private final PlayerValuationCalculator calculator = new PlayerValuationCalculator();
    private final NormalizationRangeRepository normalizationRangeRepository;

    public OrderAssetService(JpaUserEntityRepository users,
                             PlayerRepository players,
                             HoldingRepository holdings,
                             StrategyConfigRepository strategies,
                             ValuationPersistenceMapper valuationMapper,
                             NormalizationRangeRepository normalizationRangeRepository) {
        this.users = users;
        this.players = players;
        this.holdings = holdings;
        this.strategies = strategies;
        this.valuationMapper = valuationMapper;
        this.normalizationRangeRepository = normalizationRangeRepository;
    }

    // TODO: ver de hacer void
    @Transactional
    public PlayerEntity bloquearJugador(Long jugadorId) {
        return players.findByIdForUpdate(jugadorId).orElseThrow(() ->
                new OrdenException(CodigoErrorOrden.JUGADOR_NO_ENCONTRADO, "El jugador no existe"));
    }

    @Transactional
    public void validarUsuario(Long usuarioId) {
        usuarioBloqueado(usuarioId);
    }

    @Transactional
    public void validarEstrategiaActiva(Long usuarioId) {
        if (!existeEstrategiaActiva(usuarioId)) {
            throw new OrdenException(CodigoErrorOrden.ESTRATEGIA_INACTIVA,
                    "El usuario debe tener una Estrategia de Valuación activa");
        }
    }

    @Transactional(readOnly = true)
    public boolean tieneEstrategiaActiva(Long usuarioId) {
        return existeEstrategiaActiva(usuarioId);
    }

    private boolean existeEstrategiaActiva(Long usuarioId) {
        return strategies.findFirstByUserIdAndEstado(usuarioId, StrategyStatus.ACTUAL).isPresent();
    }

    @Transactional
    public void reservar(Orden orden) {
        UserEntity usuario = usuarioBloqueado(orden.getUsuarioId());
        if (orden.getTipoOperacion() == TipoOperacionOrden.COMPRA) {
            SaldoCreditos saldo = saldo(usuario);
            saldo.reservar(orden.precioMaximoTotal());
            actualizarSaldo(usuario, saldo);

            // TODO: habrá que hacer un crear del user cuando éste deje de ser Entity
            return;
        }
        Holding holding = tenenciaBloqueada(usuario.getId(), orden.getJugadorId());
        TenenciaTokens tenencia = tokens(holding);
        tenencia.reservar(orden.getCantidad());
        actualizarTenencia(holding, tenencia);

        holdings.actualizar(holding);
    }

    @Transactional
    public void liberarReserva(Orden orden) {
        if (orden.getTipoOperacion() == TipoOperacionOrden.COMPRA) {
            UserEntity usuario = usuarioBloqueado(orden.getUsuarioId());
            SaldoCreditos saldo = saldo(usuario);
            saldo.liberar(orden.precioMaximoTotal());
            actualizarSaldo(usuario, saldo);

            // TODO: habrá que hacer un crear del user cuando éste deje de ser Entity
            return;
        }
        Holding holding = tenenciaBloqueada(orden.getUsuarioId(), orden.getJugadorId());
        TenenciaTokens tenencia = tokens(holding);
        tenencia.liberar(orden.getCantidad());
        actualizarTenencia(holding, tenencia);

        holdings.actualizar(holding);
    }

    @Transactional
    public void liquidar(Orden compra, Orden venta, BigDecimal precioLiquidado,
                         BigDecimal importeComprador) {
        Long firstUserId = compra.getUsuarioId().compareTo(venta.getUsuarioId()) < 0
                ? compra.getUsuarioId() : venta.getUsuarioId();
        Long secondUserId = compra.getUsuarioId().compareTo(venta.getUsuarioId()) < 0
                ? venta.getUsuarioId() : compra.getUsuarioId();
        UserEntity firstUser = usuarioBloqueado(firstUserId);
        UserEntity secondUser = usuarioBloqueado(secondUserId);
        UserEntity comprador = compra.getUsuarioId().equals(firstUserId) ? firstUser : secondUser;
        UserEntity vendedor = venta.getUsuarioId().equals(firstUserId) ? firstUser : secondUser;
        SaldoCreditos saldoComprador = saldo(comprador);
        saldoComprador.liquidarCompra(compra.precioMaximoTotal(), importeComprador);
        actualizarSaldo(comprador, saldoComprador);
        SaldoCreditos saldoVendedor = saldo(vendedor);
        saldoVendedor.acreditar(precioLiquidado);
        actualizarSaldo(vendedor, saldoVendedor);

        Holding tenenciaVendedor = tenenciaBloqueada(vendedor.getId(), compra.getJugadorId());
        TenenciaTokens tokensVendedor = tokens(tenenciaVendedor);
        tokensVendedor.transferirBloqueados(compra.getCantidad());
        actualizarTenencia(tenenciaVendedor, tokensVendedor);
        holdings.actualizar(tenenciaVendedor);
        var tenenciaExistente = holdings.findByUserIdAndPlayerIdForUpdate(
                comprador.getId(), compra.getJugadorId());
        Holding tenenciaComprador;
        if (tenenciaExistente.isPresent()) {
            tenenciaComprador = tenenciaExistente.get();
            TenenciaTokens tokensComprador = tokens(tenenciaComprador);
            tokensComprador.recibir(compra.getCantidad());
            actualizarTenencia(tenenciaComprador, tokensComprador);
            holdings.actualizar(tenenciaComprador);
        } else {
            tenenciaComprador = crearTenencia(comprador, compra.getJugadorId(), compra.getCantidad());
            holdings.crear(tenenciaComprador);
        }
//        holdings.crear(tenenciaComprador);
    }

    @Transactional
    public boolean tieneTokensLibres(Long usuarioId, Long jugadorId, int cantidad) {
        return holdings.findByUserIdAndPlayerIdForUpdate(usuarioId, jugadorId)
                .map(holding -> tokens(holding).disponibles() >= cantidad)
                .orElse(false);
    }

    private SaldoCreditos saldo(UserEntity user) {
        return new SaldoCreditos(user.getCreditosDisponibles(), user.getCreditosBloqueados());
    }

    private void actualizarSaldo(UserEntity user, SaldoCreditos saldo) {
        user.actualizarSaldoCreditos(saldo.getDisponibles(), saldo.getBloqueados());
    }

    private TenenciaTokens tokens(Holding holding) {
        return new TenenciaTokens(holding.getTokens(), holding.getTokensBloqueados());
    }

    private void actualizarTenencia(Holding holding, TenenciaTokens tokens) {
        holding.actualizarTokens(tokens.getCantidad(), tokens.getBloqueados());
    }

    private UserEntity usuarioBloqueado(Long id) {
        return users.findByIdForUpdate(id).orElseThrow(() ->
                new OrdenException(CodigoErrorOrden.ORDEN_NO_ENCONTRADA, "El usuario no existe"));
    }

    private Holding tenenciaBloqueada(Long usuarioId, Long jugadorId) {
        return holdings.findByUserIdAndPlayerIdForUpdate(usuarioId, jugadorId).orElseThrow(() ->
                new OrdenException(CodigoErrorOrden.RECURSOS_INSUFICIENTES,
                        "El usuario no tiene tokens libres suficientes"));
    }

    private Holding crearTenencia(UserEntity comprador, Long jugadorId, int cantidad) {
        PlayerEntity player = players.findById(jugadorId).orElseThrow(() ->
                new OrdenException(CodigoErrorOrden.JUGADOR_NO_ENCONTRADO, "El jugador no existe"));
        StrategyConfigEntity active = strategies.findFirstByUserIdAndEstado(
                        comprador.getId(), StrategyStatus.ACTUAL)
                .orElseThrow(() -> new OrdenException(CodigoErrorOrden.ESTRATEGIA_INACTIVA,
                        "El comprador debe tener una Estrategia de Valuación activa"));
        PlayerSnapshot target = valuationMapper.toSnapshot(player);
        Map<Metric, BigDecimal> weights = valuationMapper.read(active.getPesos());
        StrategyConfig config = new StrategyConfig(active.getUser().getId(), active.getTipoEstrategia(), weights,
            active.getEstado(), active.getVigenteDesde());
        EnumMap<Metric, NormalizationRange> ranges = new EnumMap<>(Metric.class);
        normalizationRangeRepository.findCurrentRanges().forEach(entity ->
                ranges.put(entity.getMetric(), valuationMapper.toNormalizationRange(entity)));
        NormalizationContext context = new NormalizationContext(ranges);
        if (context.isEmpty()) {
            context = calculator.buildNormalizationContext(players.findAll().stream()
                    .map(valuationMapper::toSnapshot).toList());
            normalizationRangeRepository.replaceCurrentRanges(context.ranges().values().stream()
                    .map(range -> new MetricNormalizationEntity(
                            range.metric(), range.minimum(), range.maximum(), java.time.Instant.now()))
                    .toList());
        }
        BigDecimal unitValue = calculator.calculate(target, config, context, BigDecimal.ZERO);
        return new Holding(comprador.getId(), player.getId(), cantidad, unitValue, 0);
    }
}
