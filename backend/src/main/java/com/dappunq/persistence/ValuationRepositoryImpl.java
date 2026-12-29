package com.dappunq.persistence;

import com.dappunq.persistence.entities.ValuationEntity;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public class ValuationRepositoryImpl implements ValuationRepository {

    private final JpaValuationRepository repository;

    public ValuationRepositoryImpl(JpaValuationRepository repository) {
        this.repository = repository;
    }

    @Override
    public List<ValuationEntity> findHistoricalByUser(Long userId) {
        return repository.findHistoricalByUser(userId);
    }

    @Override
    public Optional<ValuationEntity> findCurrentByUserAndPlayer(Long userId, Long playerId) {
        return repository.findCurrentByUserAndPlayer(userId, playerId);
    }

    @Override
    public List<ValuationEntity> findAllCurrent() {
        return repository.findAllCurrent();
    }

    @Override
    public List<ValuationEntity> findAllHistorical() {
        return repository.findAllHistorical();
    }

    @Override
    public List<ValuationEntity> findAllByUserAndPlayer(Long userId, Long playerId) {
        return repository.findAllByUserAndPlayer(userId, playerId);
    }

    @Override
    public Optional<ValuationEntity> findClosestByUserAndPlayerAndDate(Long userId, Long playerId, Instant date) {
        return repository.findClosestByUserAndPlayerAndDate(userId, playerId, date);
    }

    @Override
    public ValuationEntity save(ValuationEntity valuationEntity) {
        return repository.save(valuationEntity);
    }

    @Override
    public ValuationEntity saveAndFlush(ValuationEntity valuacionActual) {
        return repository.saveAndFlush(valuacionActual);
    }

    @Override
    public List<ValuationEntity> findAll() {
        return repository.findAll();
    }
}
