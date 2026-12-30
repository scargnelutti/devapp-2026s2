package com.dappunq.persistence;

import com.dappunq.model.valuation.StrategyStatus;
import com.dappunq.persistence.entities.StrategyConfigEntity;

import java.util.List;
import java.util.Optional;

public interface StrategyConfigRepository {
    Optional<StrategyConfigEntity> findFirstByUserIdAndEstado(Long id, StrategyStatus e);
    List<StrategyConfigEntity> findAllByUserId(Long id);
    List<StrategyConfigEntity> findAllByEstado(StrategyStatus e);

    StrategyConfigEntity save(StrategyConfigEntity strategyConfigEntity);

    void delete(StrategyConfigEntity strategyConfigEntity);

    void saveAndFlush(StrategyConfigEntity strategyConfigEntity);
}
