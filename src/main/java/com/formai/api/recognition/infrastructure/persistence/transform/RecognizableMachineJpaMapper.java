package com.formai.api.recognition.infrastructure.persistence.transform;

import com.formai.api.recognition.domain.model.aggregates.RecognizableMachine;
import com.formai.api.recognition.domain.model.valueobjects.MachineId;
import com.formai.api.recognition.infrastructure.persistence.entities.RecognizableMachineJpaEntity;

import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

import java.util.UUID;

/**
 * RecognizableMachineJpaMapper for the recognition context.
 *
 * @author Gonzalo Quedena
 */
@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface RecognizableMachineJpaMapper {

    RecognizableMachineJpaEntity toEntity(RecognizableMachine domain);

    RecognizableMachine toDomain(RecognizableMachineJpaEntity entity);

    default UUID map(MachineId value) {
        return value == null ? null : value.value();
    }

    default MachineId mapMachineId(UUID value) {
        return value == null ? null : new MachineId(value);
    }
}
