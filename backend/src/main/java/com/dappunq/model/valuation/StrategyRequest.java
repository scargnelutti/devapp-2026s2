package com.dappunq.model.valuation;

import java.math.BigDecimal;
import java.util.Map;

public class StrategyRequest {

    private final StrategyType tipoEstrategia;
    private final Map<Metric, BigDecimal> weights;

    public StrategyRequest(StrategyType tipoEstrategia, Map<Metric, BigDecimal> weights) {
        this.tipoEstrategia = tipoEstrategia;
        this.weights = weights;
    }

    public StrategyType getTipoEstrategia() {
        return tipoEstrategia;
    }

    public Map<Metric, BigDecimal> getWeights() {
        return weights;
    }
}
