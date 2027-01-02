package com.dappunq.model.valuation;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.Set;

public record StrategyConfig(Long usuarioId, StrategyType tipoEstrategia, Map<Metric, BigDecimal> weights, StrategyStatus status,
                             Instant vigenteDesde) {

    public StrategyConfig {
        // TODO: poner validate primero
        weights = Map.copyOf(weights);
        validate(tipoEstrategia, weights);
    }

    // TODO: sacar este validate public
    public void validate() {
        validate(tipoEstrategia, weights);
    }

    private static void validate(StrategyType strategy, Map<Metric, BigDecimal> weights) {
        Set<Metric> required = strategy == StrategyType.ESTRATEGIA_A
                ? Metric.metricsForStrategyA()
                : Metric.metricsForStrategyB();

        if (!weights.keySet().equals(required)) {
            throw ValuationDomainException.invalidWeights("metricas requeridas incompletas");
        }

        BigDecimal sum = BigDecimal.ZERO;
        for (BigDecimal v : weights.values()) {
            if (v == null || v.signum() < 0) {
                throw ValuationDomainException.invalidWeights("no negativos");
            }
            sum = sum.add(v);
        }

        BigDecimal expectedSum = BigDecimal.valueOf(strategy == StrategyType.ESTRATEGIA_B ? 95 : 100);

        if (sum.compareTo(expectedSum) != 0) {
            throw ValuationDomainException.invalidWeights("la suma debe ser " + expectedSum);
        }
    }

}
