package com.formai.api.notifications.infrastructure.persistence.repositories;

import com.formai.api.notifications.domain.model.aggregates.PushDevice;
import com.formai.api.notifications.domain.repositories.PushDeviceRepository;
import com.formai.api.notifications.infrastructure.persistence.transform.PushDeviceJpaMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class PushDeviceRepositoryImpl implements PushDeviceRepository {

    private final PushDeviceJpaRepository jpaRepository;
    private final PushDeviceJpaMapper mapper;

    public PushDeviceRepositoryImpl(PushDeviceJpaRepository jpaRepository, PushDeviceJpaMapper mapper) {
        this.jpaRepository = jpaRepository;
        this.mapper = mapper;
    }

    @Override
    public PushDevice save(PushDevice device) {
        return mapper.toDomain(jpaRepository.save(mapper.toEntity(device)));
    }

    @Override
    public Optional<PushDevice> findByToken(String token) {
        return jpaRepository.findByToken(token).map(mapper::toDomain);
    }

    @Override
    public List<PushDevice> findAllByHolderId(String holderId) {
        return jpaRepository.findAllByHolderId(holderId).stream().map(mapper::toDomain).toList();
    }

    @Override
    public void delete(PushDevice device) {
        jpaRepository.deleteById(device.getId().value());
    }
}
