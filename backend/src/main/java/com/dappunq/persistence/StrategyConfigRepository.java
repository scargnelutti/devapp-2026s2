package com.dappunq.persistence;

import com.dappunq.model.valuation.StrategyConfig;
import com.dappunq.model.valuation.StrategyStatus;
import com.dappunq.persistence.entities.StrategyConfigEntity;

import java.util.List;
import java.util.Optional;

public interface StrategyConfigRepository {
    // TODO: no debería decir "first", ya que por invariante solo puede haber una estrategia actual o pendiente
    Optional<StrategyConfigEntity> findFirstByUserIdAndEstado(Long id, StrategyStatus e);
    List<StrategyConfigEntity> findAllByUserId(Long id);
    List<StrategyConfig> findAllByEstado(StrategyStatus e);

    StrategyConfig crear(StrategyConfig strategyConfig);

    void delete(StrategyConfigEntity strategyConfigEntity);

    void aplicarEstrategiasPendientes();
}
