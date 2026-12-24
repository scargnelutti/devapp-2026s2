package com.dappunq.persistence;

import com.dappunq.persistence.entities.HoldingEntity;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface HoldingRepository {

    List<HoldingEntity> findByUserId(Long id);
    Optional<HoldingEntity> findByUserIdAndPlayerId(Long userId, Long playerId);
    boolean existsByPlayerId(Long playerId);
    Optional<HoldingEntity> findByUserIdAndPlayerIdForUpdate(@Param("userId") Long userId,
                                                              @Param("playerId") Long playerId);
    BigDecimal valorActual(@Param("userId") Long userId);

    HoldingEntity save(HoldingEntity holdingEntity);

    long count();

    HoldingEntity saveAndFlush(HoldingEntity holding);

    List<HoldingEntity> findAll();

    Optional<HoldingEntity> findById(Long id);
}
