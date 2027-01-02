package com.dappunq.persistence;

import com.dappunq.model.valuation.Holding;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface HoldingRepository {

    List<Holding> findByUserId(Long id);
    Optional<Holding> findByUserIdAndPlayerId(Long userId, Long playerId);
    boolean existsByPlayerId(Long playerId);
    Optional<Holding> findByUserIdAndPlayerIdForUpdate(Long userId,
                                                              Long playerId);
    BigDecimal valorActual(Long userId);

    Holding crear(Holding holding);

    long count();

    List<Holding> findAll();

    Optional<Holding> findById(Long id);

    Holding actualizar(Holding holding);

}
