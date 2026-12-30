package com.dappunq.persistence;

import com.dappunq.model.valuation.StrategyStatus;
import com.dappunq.persistence.entities.StrategyConfigEntity;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class StrategyConfigRepositoryImpl implements StrategyConfigRepository {

    private final JpaStrategyConfigRepository repository;

    public StrategyConfigRepositoryImpl(JpaStrategyConfigRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<StrategyConfigEntity> findFirstByUserIdAndEstado(Long id, StrategyStatus e) {
        return repository.findFirstByUserIdAndEstado(id, e);
    }

    @Override
    public List<StrategyConfigEntity> findAllByUserId(Long id) {
        return repository.findAllByUserId(id);
    }

    @Override
    public List<StrategyConfigEntity> findAllByEstado(StrategyStatus e) {
        return repository.findAllByEstado(e);
    }

    @Override
    public StrategyConfigEntity save(StrategyConfigEntity strategyConfigEntity) {
        return repository.save(strategyConfigEntity);
    }

    @Override
    public void delete(StrategyConfigEntity strategyConfigEntity) {
        repository.delete(strategyConfigEntity);
    }

    @Override
    public void saveAndFlush(StrategyConfigEntity strategyConfigEntity) {
        repository.saveAndFlush(strategyConfigEntity);
    }
}
