package com.dappunq.persistence;

import com.dappunq.model.valuation.StrategyConfig;
import com.dappunq.persistence.entities.StrategyConfigEntity;
import com.dappunq.persistence.entities.UserEntity;
import org.springframework.stereotype.Component;

@Component
public class StrategyConfigMapper {

    private final ValuationPersistenceMapper mapper;

    public StrategyConfigMapper(ValuationPersistenceMapper mapper) {
        this.mapper = mapper;
    }

    public StrategyConfig aModelo(StrategyConfigEntity entity) {
        return new StrategyConfig(entity.getUser().getId(), entity.getTipoEstrategia(), mapper.read(entity.getPesos()),
            entity.getEstado(), entity.getVigenteDesde());
    }

    public StrategyConfigEntity desdeModelo(StrategyConfig modelo, UserEntity user) {
        return new StrategyConfigEntity(
                user,
                modelo.tipoEstrategia(),
                mapper.write(modelo.weights()),
                modelo.status(),
                modelo.vigenteDesde()
        );
    }
}
