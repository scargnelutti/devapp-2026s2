package com.dappunq.service;

import com.dappunq.exception.UserNotFoundException;
import com.dappunq.model.valuation.*;
import com.dappunq.persistence.JpaUserEntityRepository;
import com.dappunq.persistence.StrategyConfigRepository;
import com.dappunq.persistence.ValuationPersistenceMapper;
import com.dappunq.persistence.entities.UserEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;

@Service
public class StrategyConfigurationServiceImpl implements StrategyConfigurationService {

    private final JpaUserEntityRepository users;
    private final StrategyConfigRepository configs;
    private final ValuationPersistenceMapper mapper;

    public StrategyConfigurationServiceImpl(JpaUserEntityRepository users,
                                            StrategyConfigRepository configs,
                                            ValuationPersistenceMapper mapper) {
        this.users = users;
        this.configs = configs;
        this.mapper = mapper;
    }

    @Transactional
    public StrategyState configure(Long userId, StrategyRequest r) {
        StrategyType tipoEstrategia = r.getTipoEstrategia();
        Map<Metric, BigDecimal> weights = r.getWeights();

        Optional<StrategyConfig> current = configs.findFirstByUserIdAndEstado(userId, StrategyStatus.ACTUAL);
        Optional<StrategyConfig> pending = configs.findFirstByUserIdAndEstado(userId, StrategyStatus.PENDIENTE);

        if (current.isEmpty()) {
            StrategyConfig saved = configs.crear(new StrategyConfig(userId, tipoEstrategia,
                weights, StrategyStatus.ACTUAL, Instant.now()));
            return new StrategyState(saved.status(), saved.tipoEstrategia(), saved.weights(),
                saved.vigenteDesde(), null, null, null, null);
        }

        StrategyConfig actual = current.get();
        var estadoActual = actual.status();
        var tipoActual = actual.tipoEstrategia();
        var pesosActual = actual.weights();
        var vigenteDesdeActual = actual.vigenteDesde();

        pending.ifPresent(_ -> configs.deletePending(userId));
        StrategyConfig savedPendiente = configs.crear(new StrategyConfig(userId, tipoEstrategia, weights,
            StrategyStatus.PENDIENTE, Instant.now()));
        return new StrategyState(estadoActual, tipoActual, pesosActual, vigenteDesdeActual, savedPendiente.status(),
            savedPendiente.tipoEstrategia(), savedPendiente.weights(), savedPendiente.vigenteDesde());
    }

    @Transactional(readOnly = true)
    public StrategyState get(Long userId) {
        users.findById(userId).orElseThrow(UserNotFoundException::new);
        Optional<StrategyConfig> actual = configs.findFirstByUserIdAndEstado(userId, StrategyStatus.ACTUAL);
        Optional<StrategyConfig> pendiente = configs.findFirstByUserIdAndEstado(userId, StrategyStatus.PENDIENTE);
        StrategyConfig eActual;
        StrategyConfig ePendiente;

        if (actual.isEmpty()) {
            return new StrategyState(StrategyStatus.SIN_ESTRATEGIA, null, null, null, null, null, null, null);
        }

        eActual = actual.get();
        var estadoActual = eActual.status();
        var tipoActual = eActual.tipoEstrategia();
        var pesosActual = eActual.weights();
        var vigenteDeesde = eActual.vigenteDesde();

        if (pendiente.isEmpty()) {
            return new StrategyState(estadoActual, tipoActual,
                pesosActual, vigenteDeesde, null, null,
                null, null);
        }

        ePendiente = pendiente.get();
        var estadoPendiente = ePendiente.status();
        var tipoPendiente = ePendiente.tipoEstrategia();
        var pesosPendiente = ePendiente.weights();
        var vigenteDesdePendiente = ePendiente.vigenteDesde();

        return new StrategyState(estadoActual, tipoActual,
            pesosActual, vigenteDeesde, estadoPendiente, tipoPendiente,
            pesosPendiente, vigenteDesdePendiente);
    }
}
