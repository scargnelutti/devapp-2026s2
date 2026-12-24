package com.dappunq.persistence;

import com.dappunq.model.valuation.Holding;
import com.dappunq.persistence.entities.HoldingEntity;
import org.springframework.stereotype.Component;

@Component
public class HoldingMapper {

    public Holding aModelo(HoldingEntity entity) {
        return new Holding(entity.getId(), entity.getUser().getId(),
            entity.getPlayer().getId(), entity.getTokens(), entity.getValorUnitario());
    }

    public HoldingEntity desdeModelo(Holding holding) {
        return null;
    }
}
