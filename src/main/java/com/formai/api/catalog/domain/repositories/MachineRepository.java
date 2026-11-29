package com.formai.api.catalog.domain.repositories;

import com.formai.api.catalog.domain.model.aggregates.Machine;
import com.formai.api.catalog.domain.model.valueobjects.MachineId;
import com.formai.api.catalog.domain.model.valueobjects.MachineName;
import com.formai.api.catalog.domain.model.valueobjects.MachineStatus;

import java.util.List;
import java.util.Optional;

/**
 * MachineRepository for the catalog context.
 *
 * @author Gonzalo Quedena
 */
public interface MachineRepository {
    Machine save(Machine machine);

    Optional<Machine> findById(MachineId id);

    boolean existsByName(MachineName name);

    List<Machine> findAllByStatus(Optional<MachineStatus> status);
}
