package com.formai.api.catalog.interfaces.rest.transform;

import com.formai.api.catalog.domain.model.aggregates.GuideView;
import com.formai.api.catalog.interfaces.rest.resources.GuideViewResource;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface GuideViewAssembler {
    @Mapping(target = "machineId", source = "machineId.value")
    GuideViewResource toResource(GuideView view);
}
