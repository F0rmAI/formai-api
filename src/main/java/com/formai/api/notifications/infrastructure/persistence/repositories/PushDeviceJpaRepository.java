package com.formai.api.notifications.infrastructure.persistence.repositories;

import com.formai.api.notifications.infrastructure.persistence.entities.PushDeviceJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PushDeviceJpaRepository extends JpaRepository<PushDeviceJpaEntity, UUID> {

    Optional<PushDeviceJpaEntity> findByToken(String token);

    List<PushDeviceJpaEntity> findAllByHolderId(String holderId);
}
