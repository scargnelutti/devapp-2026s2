package com.dappunq.persistence;

import com.dappunq.model.valuation.Holding;
import com.dappunq.persistence.entities.HoldingEntity;
import com.dappunq.persistence.entities.PlayerEntity;
import com.dappunq.persistence.entities.UserEntity;
import org.springframework.stereotype.Component;

@Component
public class HoldingMapper {

    public Holding aModelo(HoldingEntity entity) {
        return new Holding(entity.getId(), entity.getUser().getId(),
            entity.getPlayer().getId(), entity.getTokens(), entity.getValorUnitario(), entity.getTokensBloqueados());
    }

    public HoldingEntity desdeModelo(Holding holding, UserEntity user, PlayerEntity player) {
        return new HoldingEntity(user, player, holding.getTokens(), holding.getValorUnitario());
    }

    public HoldingEntity actualizarDesdeModelo(HoldingEntity actualizado, Holding fuente, UserEntity userFuente, PlayerEntity playerFuente) {
        actualizado.setPlayer(playerFuente);
        actualizado.setUser(userFuente);
        actualizado.setTokens(fuente.getTokens());
        actualizado.setValorUnitario(fuente.getValorUnitario());
        actualizado.setTokensBloqueados(fuente.getTokensBloqueados());
        actualizado.setValorTotal(fuente.getValorTotal());
        return actualizado;
    }
}
