package com.dappunq.dto.valuation;

import com.dappunq.model.valuation.Metric;
import com.dappunq.model.valuation.StrategyRequest;
import com.dappunq.model.valuation.StrategyType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.Map;

public record StrategyRequestDTO(
        @NotNull StrategyType tipo,
        @NotEmpty Map<Metric, @NotNull @DecimalMin("0") BigDecimal> pesos
) {

    // TODO: quizá deba recibir también el usuarioId en la request
    public StrategyRequest aModelo() {
        return new StrategyRequest(tipo, pesos);
    }
}
