package com.dappunq.persistence;

import com.dappunq.model.valuation.Holding;
import com.dappunq.persistence.entities.HoldingEntity;
import org.springframework.stereotype.Component;

@Component
public class HoldingMapper {

    private final JpaUserEntityRepository userRepository;
    private final PlayerRepository playerRepository;

    public HoldingMapper(JpaUserEntityRepository userRepository, PlayerRepository playerRepository) {
        this.userRepository = userRepository;
        this.playerRepository = playerRepository;
    }


    public Holding aModelo(HoldingEntity entity) {
        return new Holding(entity.getId(), entity.getUser().getId(),
            entity.getPlayer().getId(), entity.getTokens(), entity.getValorUnitario(), entity.getTokensBloqueados());
    }

    public HoldingEntity desdeModelo(Holding holding) {
        return new HoldingEntity(userRepository.getReferenceById(holding.getUsuarioId()),
            playerRepository.getReferenceById(holding.getJugadorId()), holding.getTokens(), holding.getValorUnitario());
    }

    public HoldingEntity actualizarDesdeModelo(HoldingEntity actualizado, Holding fuente) {
        actualizado.setPlayer(playerRepository.getReferenceById(fuente.getJugadorId()));
        actualizado.setUser(userRepository.getReferenceById(fuente.getUsuarioId()));
        actualizado.setTokens(fuente.getTokens());
        actualizado.setValorUnitario(fuente.getValorUnitario());
        actualizado.setTokensBloqueados(fuente.getTokensBloqueados());
        actualizado.setValorTotal(fuente.getValorTotal());
        return actualizado;
    }
}
