package com.formai.api.catalog.infrastructure.persistence.repositories;

import com.formai.api.catalog.infrastructure.persistence.entities.GuideViewJpaEntity;

import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.*;

public interface GuideViewJpaRepository extends JpaRepository<GuideViewJpaEntity, UUID> {
    interface Count {
        UUID getMachineId();

        long getViews();
    }

    @Query(
            "select v.machineId as machineId, count(v) as views from GuideViewJpaEntity v where"
                + " v.clientId in :clients and v.viewedAt >= :start and v.viewedAt < :end group by"
                + " v.machineId")
    List<Count> countAllViews(
            @Param("clients") List<UUID> clients,
            @Param("start") Instant start,
            @Param("end") Instant end);

    @Query(
            "select v.machineId as machineId, count(v) as views from GuideViewJpaEntity v where"
                + " v.machineId in :machines and v.clientId in :clients and v.viewedAt >= :start"
                + " and v.viewedAt < :end group by v.machineId")
    List<Count> countViews(
            @Param("machines") List<UUID> machines,
            @Param("clients") List<UUID> clients,
            @Param("start") Instant start,
            @Param("end") Instant end);
}
