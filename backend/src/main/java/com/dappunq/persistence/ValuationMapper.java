package com.dappunq.persistence;

import com.dappunq.model.valuation.Valuation;
import com.dappunq.persistence.entities.PlayerEntity;
import com.dappunq.persistence.entities.UserEntity;
import com.dappunq.persistence.entities.ValuationEntity;
import org.springframework.stereotype.Component;

@Component
public class ValuationMapper {

    public Valuation aModelo(ValuationEntity entity) {
        return new Valuation(entity.getId(), entity.getUser().getId(),
            entity.getPlayer().getId(), entity.getValorUnitario(), entity.getTipoEstrategia(), entity.getEjecutadoEn(), entity.getTipoEjecucion(), entity.getIsCurrent());
    }

    public ValuationEntity desdeModelo(Valuation valuation, UserEntity user, PlayerEntity player) {
        return new ValuationEntity(user, player, valuation.getValorUnitario(), valuation.getTipoEstrategia(), valuation.getTipoEjecucion());
    }

    public ValuationEntity actualizarDesdeModelo(ValuationEntity entity, Valuation fuente, UserEntity userFuente, PlayerEntity playerFuente) {
        entity.setUser(userFuente);
        entity.setPlayer(playerFuente);
        entity.setValorUnitario(fuente.getValorUnitario());
        entity.setTipoEstrategia(fuente.getTipoEstrategia());
        entity.setEjecutadoEn(fuente.getEjecutadoEn());
        entity.setTipoEjecucion(fuente.getTipoEjecucion());
        entity.setIsCurrent(fuente.getEsActual());
        return entity;
    }
}
