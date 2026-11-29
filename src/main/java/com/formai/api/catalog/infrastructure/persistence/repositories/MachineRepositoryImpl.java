package com.formai.api.catalog.infrastructure.persistence.repositories;

import com.formai.api.catalog.domain.model.aggregates.Machine;
import com.formai.api.catalog.domain.model.valueobjects.MachineId;
import com.formai.api.catalog.domain.model.valueobjects.MachineName;
import com.formai.api.catalog.domain.model.valueobjects.MachineStatus;
import com.formai.api.catalog.domain.repositories.MachineRepository;
import com.formai.api.catalog.infrastructure.persistence.transform.MachineJpaMapper;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * MachineRepositoryImpl for the catalog context.
 *
 * @author Gonzalo Quedena
 */
@Repository
@Transactional(readOnly = true)
public class MachineRepositoryImpl implements MachineRepository {
    private final MachineJpaRepository jpaRepository;
    private final MachineJpaMapper mapper;

    public MachineRepositoryImpl(MachineJpaRepository jpaRepository, MachineJpaMapper mapper) {
        this.jpaRepository = jpaRepository;
        this.mapper = mapper;
    }

    @Transactional
    public Machine save(Machine aggregate) {
        return mapper.toDomain(jpaRepository.save(mapper.toEntity(aggregate)));
    }

    public boolean existsByName(MachineName name) {
        return jpaRepository.existsByNameIgnoreCase(name.value());
    }

    public Optional<Machine> findById(MachineId id) {
        return jpaRepository.findById(id.value()).map(mapper::toDomain);
    }

    public List<Machine> findAllByStatus(Optional<MachineStatus> status) {
        return status
                .map(s -> jpaRepository.findAllByStatusOrderByNameAsc(s.name()))
                .orElseGet(jpaRepository::findAllByOrderByNameAsc)
                .stream()
                .map(mapper::toDomain)
                .toList();
    }
}
