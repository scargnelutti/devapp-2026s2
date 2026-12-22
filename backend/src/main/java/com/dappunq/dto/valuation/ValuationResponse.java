package com.dappunq.dto.valuation;

import com.dappunq.model.valuation.ExecutionType;
import com.dappunq.model.valuation.StrategyType;

import java.math.BigDecimal;
import java.time.Instant;

public record ValuationResponse(Long usuarioId, Long jugadorId,
                                BigDecimal valorUnitario,
                                StrategyType tipoEstrategia, Instant ejecutadoEn,
                                ExecutionType tipoEjecucion) {

}
