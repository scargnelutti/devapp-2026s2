package com.dappunq.persistence;

import com.dappunq.exception.UserNotFoundException;
import com.dappunq.model.valuation.StrategyConfig;
import com.dappunq.model.valuation.StrategyStatus;
import com.dappunq.persistence.entities.StrategyConfigEntity;
import com.dappunq.persistence.entities.UserEntity;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public class StrategyConfigRepositoryImpl implements StrategyConfigRepository {

    private final JpaStrategyConfigRepository repository;
    private final StrategyConfigMapper mapper;
    private final JpaUserEntityRepository userRepository;

    public StrategyConfigRepositoryImpl(JpaStrategyConfigRepository repository, StrategyConfigMapper mapper, JpaUserEntityRepository userRepository) {
        this.repository = repository;
        this.mapper = mapper;
        this.userRepository = userRepository;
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
    public List<StrategyConfig> findAllByEstado(StrategyStatus e) {
        return repository.findAllByEstado(e).stream()
            .map(mapper::aModelo)
            .toList();
    }

    public StrategyConfig crear(StrategyConfig strategyConfig) {
        UserEntity user = userRepository.findById(strategyConfig.getUsuarioId())
            .orElseThrow(UserNotFoundException::new);
        StrategyConfigEntity entity = mapper.desdeModelo(strategyConfig, user);
        return mapper.aModelo(repository.save(entity));
    }

    @Override
    public void delete(StrategyConfigEntity strategyConfigEntity) {
        repository.delete(strategyConfigEntity);
    }

    @Override
    public void saveAndFlush(StrategyConfigEntity strategyConfigEntity) {
        repository.saveAndFlush(strategyConfigEntity);
    }

    @Override
    public void aplicarEstrategiasPendientes() {
        List<StrategyConfigEntity> pendingList = repository.findAllByEstado(StrategyStatus.PENDIENTE);
        for (StrategyConfigEntity pending : pendingList) {
            repository.findFirstByUserIdAndEstado(pending.getUser().getId(), StrategyStatus.ACTUAL)
                .ifPresent(repository::delete);
            pending.setEstado(StrategyStatus.ACTUAL);
            pending.setVigenteDesde(Instant.now());
            repository.save(pending);
        }
    }
}
