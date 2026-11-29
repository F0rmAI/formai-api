package com.formai.api.notifications.infrastructure.persistence.transform;

import com.formai.api.notifications.domain.model.aggregates.PushDevice;
import com.formai.api.notifications.domain.model.valueobjects.PushDeviceId;
import com.formai.api.notifications.infrastructure.persistence.entities.PushDeviceJpaEntity;
import org.mapstruct.Mapper;

import java.util.UUID;

@Mapper(componentModel = "spring")
public interface PushDeviceJpaMapper {

    PushDeviceJpaEntity toEntity(PushDevice device);

    PushDevice toDomain(PushDeviceJpaEntity entity);

    // required by MapStruct: single-field VOs need an explicit converter.
    default UUID map(PushDeviceId id) {
        return id == null ? null : id.value();
    }

    default PushDeviceId mapPushDeviceId(UUID value) {
        return value == null ? null : new PushDeviceId(value);
    }
}
