package com.dappunq.persistence.entities;

import com.dappunq.model.valuation.ExecutionType;
import com.dappunq.model.valuation.StrategyType;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;


@Entity @Table(name="valuaciones")
public class ValuationEntity {

    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    Long id;

    @ManyToOne(optional=false)
    @JoinColumn(name="usuario_id")
    UserEntity user;

    @ManyToOne(optional=false)
    @JoinColumn(name="jugador_id")
    PlayerEntity player;

    @Column(name="valor_unitario")
    BigDecimal valorUnitario;

    @Enumerated(EnumType.STRING)
    StrategyType tipoEstrategia;

    Instant ejecutadoEn = Instant.now();

    @Enumerated(EnumType.STRING)
    ExecutionType tipoEjecucion;

    @Column(name = "is_current")
    boolean isCurrent;

    protected ValuationEntity(){}
    public ValuationEntity(UserEntity user, PlayerEntity player,
                           BigDecimal valorUnitario, StrategyType tipoEstrategia,
                           ExecutionType tipoEjecucion) {
        this.user = user;
        this.player = player;
        this.valorUnitario = valorUnitario;
        this.tipoEstrategia = tipoEstrategia;
        this.tipoEjecucion = tipoEjecucion;
        this.isCurrent = true;
    }

    public Long getId() {
        return id;
    }

    public UserEntity getUser() {
        return user;
    }

    public PlayerEntity getPlayer() {
        return player;
    }

    public BigDecimal getValorUnitario(){return valorUnitario;}
    public StrategyType getTipoEstrategia(){return tipoEstrategia;}
    public Instant getEjecutadoEn(){return ejecutadoEn;}
    public ExecutionType getTipoEjecucion(){return tipoEjecucion;}
    public void setIsCurrent(boolean current) {
        isCurrent = current;
    }
    public boolean getIsCurrent() {
        return isCurrent;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setUser(UserEntity user) {
        this.user = user;
    }

    public void setPlayer(PlayerEntity player) {
        this.player = player;
    }

    public void setValorUnitario(BigDecimal valorUnitario) {
        this.valorUnitario = valorUnitario;
    }

    public void setTipoEstrategia(StrategyType estrategia) {
        this.tipoEstrategia = estrategia;
    }

    public void setEjecutadoEn(Instant ejecutadoEn) {
        this.ejecutadoEn = ejecutadoEn;
    }

    public void setTipoEjecucion(ExecutionType tipoEjecucion) {
        this.tipoEjecucion = tipoEjecucion;
    }

}
