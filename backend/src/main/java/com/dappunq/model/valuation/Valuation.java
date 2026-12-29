package com.dappunq.model.valuation;

import java.math.BigDecimal;
import java.time.Instant;

public class Valuation {

    private final Long id;
    private final Long usuarioId;
    private final Long jugadorId;
    private final BigDecimal valorUnitario;
    private final StrategyType tipoEstrategia;
    private final Instant ejecutadoEn;
    private final ExecutionType tipoEjecucion;
    private boolean esActual;

    public Valuation(Long id, Long usuarioId, Long jugadorId,
                     BigDecimal valorUnitario,
                     StrategyType tipoEstrategia, Instant ejecutadoEn,
                     ExecutionType tipoEjecucion, boolean esActual) {
        this.id = id;
        this.usuarioId = usuarioId;
        this.jugadorId = jugadorId;
        this.valorUnitario = valorUnitario;
        this.tipoEstrategia = tipoEstrategia;
        this.ejecutadoEn = ejecutadoEn;
        this.tipoEjecucion = tipoEjecucion;
        this.esActual = esActual;
    }

    public Valuation(Long usuarioId, Long jugadorId,
                     BigDecimal valorUnitario,
                     StrategyType tipoEstrategia, Instant ejecutadoEn,
                     ExecutionType tipoEjecucion, boolean esActual) {
        this.id = null;
        this.usuarioId = usuarioId;
        this.jugadorId = jugadorId;
        this.valorUnitario = valorUnitario;
        this.tipoEstrategia = tipoEstrategia;
        this.ejecutadoEn = ejecutadoEn;
        this.tipoEjecucion = tipoEjecucion;
        this.esActual = esActual;
    }

    public Long getId() { return id; }
    public Long getUsuarioId() { return usuarioId; }
    public Long getJugadorId() { return jugadorId; }
    public BigDecimal getValorUnitario() { return valorUnitario; }
    public StrategyType getTipoEstrategia() { return tipoEstrategia; }
    public Instant getEjecutadoEn() { return ejecutadoEn; }
    public ExecutionType getTipoEjecucion() { return tipoEjecucion; }
    public boolean getEsActual() { return esActual; }

    public void marcarComoNoActual() {
        this.esActual = false;
    }

}
