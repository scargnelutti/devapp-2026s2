package com.dappunq.service;

import com.dappunq.exception.PlayerNotFoundException;
import com.dappunq.model.valuation.*;
import com.dappunq.persistence.*;
import com.dappunq.persistence.entities.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;

@Service
public class WeeklyValuationService {

    private static final Logger log = LoggerFactory.getLogger(WeeklyValuationService.class);

    private final ScrapingService scrapingService;
    private final PlayerRepository playerRepository;
    private final StrategyConfigRepository strategyConfigRepository;
    private final HoldingRepository holdingRepository;
    private final ValuationRepository valuationRepository;
    private final ValuationPersistenceMapper mapper;
    private final NormalizationRangeRepository normalizationRangeRepository;
    private final PlayerValuationCalculator calculator = new PlayerValuationCalculator();
    private final UserRepository userRepository;

    private final Clock clock = Clock.system(ZoneId.of("America/Argentina/Buenos_Aires"));

    public WeeklyValuationService(ScrapingService scrapingService,
                                  PlayerRepository playerRepository,
                                  StrategyConfigRepository strategyConfigRepository,
                                  HoldingRepository holdingRepository,
                                  ValuationRepository valuationRepository,
                                  ValuationPersistenceMapper mapper,
                                  NormalizationRangeRepository normalizationRangeRepository, UserRepository userRepository) {
        this.scrapingService = scrapingService;
        this.playerRepository = playerRepository;
        this.strategyConfigRepository = strategyConfigRepository;
        this.holdingRepository = holdingRepository;
        this.valuationRepository = valuationRepository;
        this.mapper = mapper;
        this.normalizationRangeRepository = normalizationRangeRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public RecalculationSummary execute(ExecutionType executionType) {
        int playersLimit = 500;
        log.info("Iniciando ejecucion de valuacion tipo {} con limite de {} jugadores", executionType, playersLimit);
        scrapingService.scrape(playersLimit);

        List<PlayerEntity> snapshot = playerRepository.findAll();
        if (snapshot.isEmpty()) {
            log.error("Fallo de snapshot: la lista de jugadores obtenida tras el scrape esta vacia o incompleta");
            throw ValuationDomainException.snapshotFailure("Snapshot de jugadores vacio o incompleto");
        }

        List<PlayerSnapshot> playerSnapshots = snapshot.stream().map(mapper::toSnapshot).toList();
        NormalizationContext context = calculator.buildNormalizationContext(playerSnapshots);
        Instant calculatedAt = Instant.now(clock);
        List<MetricNormalizationEntity> ranges = context.ranges().values().stream()
                .map(range -> new MetricNormalizationEntity(
                        range.metric(), range.minimum(), range.maximum(), calculatedAt))
                .toList();
        normalizationRangeRepository.replaceCurrentRanges(ranges);

        // 1. Aplicar estrategias pendientes antes de recalcular
        List<StrategyConfigEntity> pendingList = strategyConfigRepository.findAllByEstado(StrategyStatus.PENDIENTE);
        log.info("Aplicando {} estrategias pendientes a estado ACTUAL", pendingList.size());
        for (StrategyConfigEntity pending : pendingList) {
            strategyConfigRepository.findFirstByUserIdAndEstado(pending.getUser().getId(), StrategyStatus.ACTUAL)
                    .ifPresent(strategyConfigRepository::delete);
            pending.setEstado(StrategyStatus.ACTUAL);
            pending.setVigenteDesde(Instant.now(clock));
            strategyConfigRepository.save(pending);
        }

        // 2. Recalcular tenencias de usuarios con tipo actual (omitir usuarios sin tipo)
        List<StrategyConfigEntity> activeConfigs = strategyConfigRepository.findAllByEstado(StrategyStatus.ACTUAL);
        int recalculatedHoldings = 0;
        /*
         TODO: optimizar
         1. quizá deba ser pragmático y recibir la Entity de una
         2. O calcular el valor en la DB.
         3. O hacer un find del player, pero eso es muy costoso (creo que N+1)
         */
        for (StrategyConfigEntity activeConfig : activeConfigs) {
            Long userId = activeConfig.getUser().getId();
            StrategyConfig domain = new StrategyConfig(activeConfig.getTipoEstrategia(), mapper.read(activeConfig.getPesos()));
            List<Holding> userHoldings = holdingRepository.findByUserId(userId);

            for (Holding holding : userHoldings) {
                PlayerEntity player = playerRepository.findById(holding.getJugadorId())
                    .orElseThrow(() -> new PlayerNotFoundException(holding.getJugadorId()));
                PlayerSnapshot playerSnapshot = mapper.toSnapshot(player);
                BigDecimal unitValue = calculator.calculate(playerSnapshot, domain, context,
                        holding.getValorUnitario());
                holding.valuate(unitValue);
                holdingRepository.actualizar(holding);

                ValuationEntity valuacionActual = valuationRepository.findCurrentByUserAndPlayer(holding.getUsuarioId(), holding.getJugadorId())
                    .orElseThrow(() -> new ValuationDomainException("Si existe la tenencia, entonces debe existir al menos una valuacion"));

                valuacionActual.setIsCurrent(false);
                valuationRepository.saveAndFlush(valuacionActual);
                valuationRepository.save(new ValuationEntity(
                    userRepository.getReferenceById(holding.getUsuarioId()),
                    playerRepository.getReferenceById(holding.getJugadorId()),
                    unitValue,
                    domain.tipo(),
                    executionType
                ));
                recalculatedHoldings++;
            }
        }

        log.info("Valuacion tipo {} completada. Jugadores: {}, tenencias recalculadas: {}", executionType, snapshot.size(), recalculatedHoldings);
        return new RecalculationSummary("COMPLETED", snapshot.size(), recalculatedHoldings, Instant.now(clock));
    }
}
