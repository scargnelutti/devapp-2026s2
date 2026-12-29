package com.dappunq.persistence;

import com.dappunq.model.valuation.Valuation;
import com.dappunq.persistence.entities.PlayerEntity;
import com.dappunq.persistence.entities.UserEntity;
import com.dappunq.persistence.entities.ValuationEntity;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public class ValuationRepositoryImpl implements ValuationRepository {

    private final JpaValuationRepository repository;
    private final ValuationMapper mapper;
    private final JpaUserEntityRepository userRepository;
    private final PlayerRepository playerRepository;

    public ValuationRepositoryImpl(JpaValuationRepository repository, ValuationMapper valuationMapper,
                                   JpaUserEntityRepository userRepository, PlayerRepository playerRepository) {
        this.repository = repository;
        this.mapper = valuationMapper;
        this.userRepository = userRepository;
        this.playerRepository = playerRepository;
    }

    @Override
    public List<Valuation> findHistoricalByUser(Long userId) {
        return repository.findHistoricalByUser(userId).stream()
            .map(mapper::aModelo)
            .toList();
    }

    @Override
    public Optional<Valuation> findCurrentByUserAndPlayer(Long userId, Long playerId) {
        return repository.findCurrentByUserAndPlayer(userId, playerId)
            .map(mapper::aModelo);
    }

    @Override
    public List<Valuation> findAllCurrent() {
        return repository.findAllCurrent().stream()
            .map(mapper::aModelo)
            .toList();
    }

    @Override
    public List<Valuation> findAllHistorical() {
        return repository.findAllHistorical().stream()
            .map(mapper::aModelo)
            .toList();
    }

    @Override
    public List<Valuation> findAllByUserAndPlayer(Long userId, Long playerId) {
        return repository.findAllByUserAndPlayer(userId, playerId).stream()
            .map(mapper::aModelo)
            .toList();
    }

    @Override
    public Optional<Valuation> findClosestByUserAndPlayerAndDate(Long userId, Long playerId, Instant date) {
        return repository.findClosestByUserAndPlayerAndDate(userId, playerId, date)
            .map(mapper::aModelo);
    }

    @Override
    public Valuation crear(Valuation valuation) {
        UserEntity user = userRepository.getReferenceById(valuation.getUsuarioId());
        PlayerEntity player = playerRepository.getReferenceById(valuation.getJugadorId());
        return mapper.aModelo(repository.save(mapper.desdeModelo(valuation, user, player)));
    }

    @Override
    public List<Valuation> findAll() {
        return repository.findAll().stream()
            .map(mapper::aModelo)
            .toList();
    }

    @Override
    public Valuation actualizar(Valuation valuation) {
        ValuationEntity entity = repository.findById(valuation.getId())
            .orElseThrow(() -> new IllegalArgumentException("Valuation not found with id: " + valuation.getId()));
        entity.setIsCurrent(false);
        repository.saveAndFlush(entity); // saveAndFlush needed to satisfy constraint idx_unique_active_valuation

        UserEntity user = userRepository.getReferenceById(valuation.getUsuarioId());
        PlayerEntity player = playerRepository.getReferenceById(valuation.getJugadorId());

        return mapper.aModelo(repository.save(mapper.desdeModelo(valuation, user, player)));
    }

}
