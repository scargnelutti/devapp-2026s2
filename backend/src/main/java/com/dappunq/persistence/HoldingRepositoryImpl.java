package com.dappunq.persistence;

import com.dappunq.persistence.entities.HoldingEntity;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public class HoldingRepositoryImpl implements HoldingRepository {

    private final JpaHoldingRepository repository;
    private final HoldingMapper mapper;

    public HoldingRepositoryImpl(JpaHoldingRepository repository, HoldingMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public List<HoldingEntity> findByUserId(Long id) {
        return repository.findByUserId(id);
    }

    @Override
    public Optional<HoldingEntity> findByUserIdAndPlayerId(Long userId, Long playerId) {
        return repository.findByUserIdAndPlayerId(userId, playerId);
    }

    @Override
    public boolean existsByPlayerId(Long playerId) {
        return repository.existsByPlayerId(playerId);
    }

    @Override
    public Optional<HoldingEntity> findByUserIdAndPlayerIdForUpdate(Long userId, Long playerId) {
        return repository.findByUserIdAndPlayerIdForUpdate(userId, playerId);
    }

    @Override
    public BigDecimal valorActual(Long userId) {
        return repository.valorActual(userId);
    }

    @Override
    public HoldingEntity save(HoldingEntity holdingEntity) {
        return repository.save(holdingEntity);
    }

    @Override
    public long count() {
        return repository.count();
    }

    @Override
    public HoldingEntity saveAndFlush(HoldingEntity holding) {
        return repository.saveAndFlush(holding);
    }

    @Override
    public List<HoldingEntity> findAll() {
        return repository.findAll();
    }

    @Override
    public Optional<HoldingEntity> findById(Long id) {
        return repository.findById(id);
    }
}
