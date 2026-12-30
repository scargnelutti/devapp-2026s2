package com.dappunq.model.valuation;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.Set;

public record StrategyConfig(Long usuarioId, StrategyType tipo, Map<Metric, BigDecimal> weights, StrategyStatus status,
                             Instant vigenciaDesde) {

    public StrategyConfig {
        // TODO: poner validate primero
        weights = Map.copyOf(weights);
        validate(tipo, weights);
    }

    public void validate() {
        validate(tipo, weights);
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

    public Long getUsuarioId() {
        return this.usuarioId;
    }

    public StrategyType getTipo() {
        return tipo;
    }
}
