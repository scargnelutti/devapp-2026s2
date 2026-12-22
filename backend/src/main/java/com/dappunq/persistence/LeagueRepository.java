package com.dappunq.persistence;

import com.dappunq.persistence.entities.LeagueEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface LeagueRepository extends JpaRepository<LeagueEntity, Long> {
    Optional<LeagueEntity> findByExternalId(Long externalId);

    List<LeagueEntity> findByExternalIdIn(Collection<Long> externalIds);
}
