package com.dappunq.persistence;

import com.dappunq.model.valuation.Valuation;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface ValuationRepository {

    List<Valuation> findHistoricalByUser(Long userId);

    Optional<Valuation> findCurrentByUserAndPlayer(
        Long userId,
        Long playerId
    );

    List<Valuation> findAllCurrent();

    List<Valuation> findAllHistorical();

    List<Valuation> findAllByUserAndPlayer(
        Long userId,
        Long playerId
    );

    Optional<Valuation> findClosestByUserAndPlayerAndDate(
        Long userId,
        Long playerId,
        Instant date
    );

    Valuation crear(Valuation valuation);

    List<Valuation> findAll();

    Valuation actualizar(Valuation valuation);
}
