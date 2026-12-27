package com.dappunq.persistence;

import com.dappunq.model.valuation.Holding;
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
    public List<Holding> findByUserId(Long id) {
        return repository.findByUserId(id).stream()
            .map(mapper::aModelo)
            .toList();
    }

    @Override
    public Optional<Holding> findByUserIdAndPlayerId(Long userId, Long playerId) {
        return repository.findByUserIdAndPlayerId(userId, playerId).map(mapper::aModelo);
    }

    @Override
    public boolean existsByPlayerId(Long playerId) {
        return repository.existsByPlayerId(playerId);
    }

    @Override
    public Optional<Holding> findByUserIdAndPlayerIdForUpdate(Long userId, Long playerId) {
        return repository.findByUserIdAndPlayerIdForUpdate(userId, playerId).map(mapper::aModelo);
    }

    @Override
    public BigDecimal valorActual(Long userId) {
        return repository.valorActual(userId);
    }

    @Override
    public Holding crear(Holding holding) {
        return mapper.aModelo(repository.save(mapper.desdeModelo(holding)));
    }

    @Override
    public long count() {
        return repository.count();
    }

    @Override
    public List<Holding> findAll() {
        return repository.findAll().stream()
            .map(mapper::aModelo)
            .toList();
    }

    @Override
    public Optional<Holding> findById(Long id) {
        return repository.findById(id).map(mapper::aModelo);
    }

    @Override
    public Holding actualizar(Holding holding) {
        HoldingEntity entity = repository.findById(holding.getId())
                .orElseThrow(() -> new IllegalArgumentException("Holding not found with id: " + holding.getId()));
        HoldingEntity updatedEntity = mapper.actualizarDesdeModelo(entity, holding);
        return mapper.aModelo(repository.save(updatedEntity));
    }

}
