package com.dappunq.persistence;

import com.dappunq.model.valuation.Holding;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface HoldingRepository {

    List<Holding> findByUserId(Long id);
    Optional<Holding> findByUserIdAndPlayerId(Long userId, Long playerId);
    boolean existsByPlayerId(Long playerId);
    Optional<Holding> findByUserIdAndPlayerIdForUpdate(@Param("userId") Long userId,
                                                              @Param("playerId") Long playerId);
    BigDecimal valorActual(@Param("userId") Long userId);

    Holding crear(Holding holding);

    long count();

    List<Holding> findAll();

    Optional<Holding> findById(Long id);

    Holding actualizar(Holding holding);

}
