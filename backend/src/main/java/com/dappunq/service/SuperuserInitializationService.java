package com.dappunq.service;

import com.dappunq.model.valuation.*;
import com.dappunq.persistence.JpaUserEntityRepository;
import com.dappunq.persistence.StrategyConfigRepository;
import com.dappunq.persistence.ValuationPersistenceMapper;
import com.dappunq.persistence.entities.StrategyConfigEntity;
import com.dappunq.persistence.entities.UserEntity;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.EnumMap;
import java.util.Map;

@Service
public class SuperuserInitializationService {

    public static final String DEFAULT_SUPERUSER_NAME = "superuser";
    // TODO: desacoplar de JPA
    private final JpaUserEntityRepository userRepository;
    private final StrategyConfigRepository strategyConfigRepository;
    private final HoldingsValuationService holdingsValuationService;
    private final ValuationPersistenceMapper mapper;
    private final PasswordEncoder passwordEncoder;
    private final InitialHoldingsService initialHoldingsService;

    @Value("${valuation.superuser.username:superuser}")
    private String superuserUsername = DEFAULT_SUPERUSER_NAME;

    public SuperuserInitializationService(JpaUserEntityRepository userRepository,
                                          StrategyConfigRepository strategyConfigRepository,
                                          ValuationPersistenceMapper mapper,
                                          PasswordEncoder passwordEncoder,
                                          HoldingsValuationService holdingsValuationService,
                                          InitialHoldingsService initialHoldingsService) {
        this.userRepository = userRepository;
        this.strategyConfigRepository = strategyConfigRepository;
        this.mapper = mapper;
        this.passwordEncoder = passwordEncoder;
        this.holdingsValuationService = holdingsValuationService;
        this.initialHoldingsService = initialHoldingsService;
    }

    public UserEntity getOrCreateSuperuser() {
        return userRepository.findByNombreIgnoreCase(superuserUsername)
                .orElseGet(() -> userRepository.save(new UserEntity(
                        superuserUsername,
                        "superuser@example.com",
                        passwordEncoder.encode("superuser_password")
                )));
    }

    public StrategyConfigEntity initializeSuperuserStrategy(UserEntity superuser) {
        return strategyConfigRepository.findFirstByUserIdAndEstado(superuser.getId(), StrategyStatus.ACTUAL)
                .orElseGet(() -> {
                    Map<Metric, BigDecimal> weights = new EnumMap<>(Metric.class);
                    weights.put(Metric.GOALS, BigDecimal.valueOf(30));
                    weights.put(Metric.ASSISTS, BigDecimal.valueOf(25));
                    weights.put(Metric.PASS_SUCCESS_PERCENTAGE, BigDecimal.valueOf(15));
                    weights.put(Metric.AERIALS_WON, BigDecimal.valueOf(15));
                    weights.put(Metric.TIMES_MAN_OF_THE_MATCH, BigDecimal.valueOf(15));

                    StrategyConfig config = strategyConfigRepository.crear(new StrategyConfig(
                        superuser.getId(),
                        StrategyType.ESTRATEGIA_A,
                        weights,
                        StrategyStatus.ACTUAL,
                        Instant.now()
                    ));
                    // TODO: temporal hasta migrar todo el StratRepository a modelo. Debe devolverse config
                    return new StrategyConfigEntity(
                            superuser,
                            config.tipo(),
                            mapper.write(config.weights()),
                            config.status(),
                            config.vigenciaDesde()
                    );
                });
    }

    @Transactional
    public void initializeSuperuser() {
        // TODO: ver de poner todo dentro del if
        UserEntity superuser = getOrCreateSuperuser();
        if (initialHoldingsService.thereAreNoHoldings()) {
            initialHoldingsService.initializeHoldingsForAllPlayers(superuser);
            StrategyConfigEntity config = initializeSuperuserStrategy(superuser);
            holdingsValuationService.revalue(superuser.getId(), config, ExecutionType.MANUAL);
        }
    }
}
