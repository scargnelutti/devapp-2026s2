package com.dappunq.unit;

import com.dappunq.model.valuation.*;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.EnumMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class StrategyConfigTest {

    @Test
    void validaEstrategias() {
        var m = new EnumMap<Metric, BigDecimal>(Metric.class);
        Map<Metric, BigDecimal> pesoInvalido = Map.of(Metric.GOALS, BigDecimal.ONE);
        for (Metric x : Metric.metricsForStrategyA())
            m.put(x, BigDecimal.valueOf(20));
        assertDoesNotThrow(() -> new StrategyConfig(null, StrategyType.ESTRATEGIA_A, m, StrategyStatus.ACTUAL,
            Instant.now()));
        assertThrows(ValuationDomainException.class,() -> new StrategyConfig(null, StrategyType.ESTRATEGIA_A,
            pesoInvalido, StrategyStatus.ACTUAL, Instant.now()));
    }
}
