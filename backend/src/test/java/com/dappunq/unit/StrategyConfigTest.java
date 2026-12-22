package com.dappunq.unit;

import com.dappunq.model.valuation.Metric;
import com.dappunq.model.valuation.StrategyConfig;
import com.dappunq.model.valuation.StrategyType;
import com.dappunq.model.valuation.ValuationDomainException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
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
        assertDoesNotThrow(() -> new StrategyConfig(StrategyType.ESTRATEGIA_A, m));
        assertThrows(ValuationDomainException.class,() -> new StrategyConfig(StrategyType.ESTRATEGIA_A, pesoInvalido));
    }
}
