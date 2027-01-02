package com.dappunq.controller.mapper;

import com.dappunq.dto.valuation.*;
import com.dappunq.model.valuation.*;
import com.dappunq.persistence.entities.HoldingEntity;
import com.dappunq.persistence.entities.StrategyConfigEntity;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;

@Component
public class ValuationDtoMapper {

    public StrategyStateResponse toResponse(StrategyState state) {
        if (state == null) {
            return null;
        }
        StrategyConfigDto actualDto = (state.getTipoEstrategiaActual() != null)
                ? new StrategyConfigDto(state.getTipoEstrategiaActual(), state.getPesosActual(), state.getVigenteDesdeActual())
                : null;
        StrategyConfigDto pendienteDto = (state.getTipoEstrategiaPendiente() != null)
                ? new StrategyConfigDto(state.getTipoEstrategiaPendiente(), state.getPesosPendiente(), state.getVigenteDesdePendiente())
                : null;
        return new StrategyStateResponse(
                state.getTipoEstrategiaActual(),
                state.getPesosActual(),
                state.getEstadoActual(),
                state.getVigenteDesdeActual(),
                actualDto,
                pendienteDto
        );
    }

    public HoldingResponse toResponse(Holding h) {
        if (h == null) {
            return null;
        }
        return new HoldingResponse(
                h.getId(),
                h.getUsuarioId(),
                h.getJugadorId(),
                h.getTokens(),
                h.getValorTotal(),
                h.getValorUnitario()
        );
    }

    public ValuationResponse toResponse(Valuation r) {
        if (r == null) {
            return null;
        }
        return new ValuationResponse(
            r.getUsuarioId(),
            r.getJugadorId(),
            r.getValorUnitario(),
            r.getTipoEstrategia(),
            r.getEjecutadoEn(),
            r.getTipoEjecucion()
        );
    }

    public RecalculationResult toResponse(RecalculationSummary summary) {
        if (summary == null) {
            return null;
        }
        return new RecalculationResult(
                summary.getStatus(),
                summary.getPlayersScraped(),
                summary.getRecalculatedHoldings(),
                summary.getExecutedAt()
        );
    }

}
