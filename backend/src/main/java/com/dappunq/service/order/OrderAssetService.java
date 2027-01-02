package com.dappunq.service.order;

import com.dappunq.model.User;
import com.dappunq.model.order.Orden;
import com.dappunq.model.order.SaldoCreditos;
import com.dappunq.model.order.TenenciaTokens;
import com.dappunq.model.order.TipoOperacionOrden;
import com.dappunq.model.order.exception.CodigoErrorOrden;
import com.dappunq.model.order.exception.OrdenException;
import com.dappunq.model.valuation.*;
import com.dappunq.persistence.*;
import com.dappunq.persistence.entities.MetricNormalizationEntity;
import com.dappunq.persistence.entities.PlayerEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.Map;

@Service
public class OrderAssetService {
    private final UserRepository users;
    private final PlayerRepository players;
    private final HoldingRepository holdings;
    private final StrategyConfigRepository strategies;
    private final ValuationPersistenceMapper valuationMapper;
    private final PlayerValuationCalculator calculator = new PlayerValuationCalculator();
    private final NormalizationRangeRepository normalizationRangeRepository;

    public OrderAssetService(UserRepository users,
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
        User usuario = usuarioBloqueado(orden.getUsuarioId());
        if (orden.getTipoOperacion() == TipoOperacionOrden.COMPRA) {
            // TODO: delegar al usuario el manejo del saldo (en otras palabras, evitar ese getSaldo y setSaldo)
            SaldoCreditos saldo = usuario.getSaldoCreditos();
            saldo.reservar(orden.precioMaximoTotal());
            usuario.setSaldoCreditos(saldo);

            // TODO: habrá que hacer un crear del user cuando éste deje de ser Entity
            users.actualizar(usuario);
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
            User usuario = usuarioBloqueado(orden.getUsuarioId());
            SaldoCreditos saldo = usuario.getSaldoCreditos();
            saldo.liberar(orden.precioMaximoTotal());
            usuario.setSaldoCreditos(saldo);

            // TODO: habrá que hacer un crear del user cuando éste deje de ser Entity
            users.actualizar(usuario);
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
        // TODO: evaluar delegar a Holding algunas tareas
        Long firstUserId = compra.getUsuarioId().compareTo(venta.getUsuarioId()) < 0
                ? compra.getUsuarioId() : venta.getUsuarioId();
        Long secondUserId = compra.getUsuarioId().compareTo(venta.getUsuarioId()) < 0
                ? venta.getUsuarioId() : compra.getUsuarioId();
        User firstUser = usuarioBloqueado(firstUserId);
        User secondUser = usuarioBloqueado(secondUserId);
        User comprador = compra.getUsuarioId().equals(firstUserId) ? firstUser : secondUser;
        User vendedor = venta.getUsuarioId().equals(firstUserId) ? firstUser : secondUser;
        SaldoCreditos saldoComprador = comprador.getSaldoCreditos();
        saldoComprador.liquidarCompra(compra.precioMaximoTotal(), importeComprador);
        comprador.setSaldoCreditos(saldoComprador);
        SaldoCreditos saldoVendedor = vendedor.getSaldoCreditos();
        saldoVendedor.acreditar(precioLiquidado);
        vendedor.setSaldoCreditos(saldoVendedor);
        users.actualizar(comprador);
        users.actualizar(vendedor);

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

    }

    @Transactional
    public boolean tieneTokensLibres(Long usuarioId, Long jugadorId, int cantidad) {
        return holdings.findByUserIdAndPlayerIdForUpdate(usuarioId, jugadorId)
                .map(holding -> tokens(holding).disponibles() >= cantidad)
                .orElse(false);
    }

    private SaldoCreditos saldo(User user) {
        return user.getSaldoCreditos();
    }

    private void actualizarSaldo(User user, SaldoCreditos saldo) {
        user.setSaldoCreditos(saldo);
    }

    private TenenciaTokens tokens(Holding holding) {
        return new TenenciaTokens(holding.getTokens(), holding.getTokensBloqueados());
    }

    private void actualizarTenencia(Holding holding, TenenciaTokens tokens) {
        holding.actualizarTokens(tokens.getCantidad(), tokens.getBloqueados());
    }

    private User usuarioBloqueado(Long id) {
        return users.findByIdForUpdate(id).orElseThrow(() ->
                new OrdenException(CodigoErrorOrden.ORDEN_NO_ENCONTRADA, "El usuario no existe"));
    }

    private Holding tenenciaBloqueada(Long usuarioId, Long jugadorId) {
        return holdings.findByUserIdAndPlayerIdForUpdate(usuarioId, jugadorId).orElseThrow(() ->
                new OrdenException(CodigoErrorOrden.RECURSOS_INSUFICIENTES,
                        "El usuario no tiene tokens libres suficientes"));
    }

    private Holding crearTenencia(User comprador, Long jugadorId, int cantidad) {
        PlayerEntity player = players.findById(jugadorId).orElseThrow(() ->
                new OrdenException(CodigoErrorOrden.JUGADOR_NO_ENCONTRADO, "El jugador no existe"));
        StrategyConfig active = strategies.findFirstByUserIdAndEstado(
                        comprador.getId(), StrategyStatus.ACTUAL)
                .orElseThrow(() -> new OrdenException(CodigoErrorOrden.ESTRATEGIA_INACTIVA,
                        "El comprador debe tener una Estrategia de Valuación activa"));
        PlayerSnapshot target = valuationMapper.toSnapshot(player);
        Map<Metric, BigDecimal> weights = active.weights();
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
        BigDecimal unitValue = calculator.calculate(target, active, context, BigDecimal.ZERO);
        return new Holding(comprador.getId(), player.getId(), cantidad, unitValue, 0);
    }
}
