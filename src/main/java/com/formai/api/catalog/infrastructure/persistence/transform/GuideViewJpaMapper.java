package com.formai.api.catalog.infrastructure.persistence.transform;

import com.formai.api.catalog.domain.model.aggregates.GuideView;
import com.formai.api.catalog.domain.model.valueobjects.*;
import com.formai.api.catalog.infrastructure.persistence.entities.GuideViewJpaEntity;

import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

import java.util.UUID;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface GuideViewJpaMapper {
    GuideViewJpaEntity toEntity(GuideView view);

    GuideView toDomain(GuideViewJpaEntity view);

    default UUID map(GuideViewId id) {
        return id == null ? null : id.value();
    }

    default UUID map(MachineId id) {
        return id == null ? null : id.value();
    }

    default UUID map(ClientId id) {
        return id == null ? null : id.value();
    }

    default GuideViewId viewId(UUID id) {
        return id == null ? null : new GuideViewId(id);
    }

    default MachineId machineId(UUID id) {
        return id == null ? null : new MachineId(id);
    }

    default ClientId clientId(UUID id) {
        return id == null ? null : new ClientId(id);
    }
}
