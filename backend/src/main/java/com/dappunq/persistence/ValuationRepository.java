package com.dappunq.persistence;

import com.dappunq.persistence.entities.ValuationEntity;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface ValuationRepository {

    List<ValuationEntity> findHistoricalByUser(Long userId);

    Optional<ValuationEntity> findCurrentByUserAndPlayer(
        Long userId,
        Long playerId
    );

    List<ValuationEntity> findAllCurrent();

    List<ValuationEntity> findAllHistorical();

    List<ValuationEntity> findAllByUserAndPlayer(
        Long userId,
        Long playerId
    );

    Optional<ValuationEntity> findClosestByUserAndPlayerAndDate(
        Long userId,
        Long playerId,
        Instant date
    );

    ValuationEntity save(ValuationEntity valuationEntity);

    ValuationEntity saveAndFlush(ValuationEntity valuacionActual);

    List<ValuationEntity> findAll();
}
