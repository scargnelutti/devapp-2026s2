package com.dappunq.persistence;

import com.dappunq.model.valuation.Holding;
import com.dappunq.persistence.entities.HoldingEntity;
import com.dappunq.persistence.entities.PlayerEntity;
import com.dappunq.persistence.entities.UserEntity;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public class HoldingRepositoryImpl implements HoldingRepository {

    private final JpaHoldingRepository repository;
    private final HoldingMapper mapper;
    private final JpaUserEntityRepository userRepository;
    private final PlayerRepository playerRepository;

    public HoldingRepositoryImpl(JpaHoldingRepository repository, HoldingMapper mapper, JpaUserEntityRepository userRepository, PlayerRepository playerRepository) {
        this.repository = repository;
        this.mapper = mapper;
        this.userRepository = userRepository;
        this.playerRepository = playerRepository;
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
        UserEntity user = userRepository.getReferenceById(holding.getUsuarioId());
        PlayerEntity player = playerRepository.getReferenceById(holding.getJugadorId());

        return mapper.aModelo(repository.save(mapper.desdeModelo(holding, user, player)));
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
        UserEntity user = userRepository.getReferenceById(holding.getUsuarioId());
        PlayerEntity player = playerRepository.getReferenceById(holding.getJugadorId());

        HoldingEntity updatedEntity = mapper.actualizarDesdeModelo(entity, holding, user, player);
        return mapper.aModelo(repository.save(updatedEntity));
    }

}
