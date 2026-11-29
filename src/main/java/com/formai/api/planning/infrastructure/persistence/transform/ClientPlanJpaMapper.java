package com.formai.api.planning.infrastructure.persistence.transform;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.formai.api.planning.domain.model.valueobjects.AssignmentNote;
import com.formai.api.planning.domain.model.valueobjects.ExerciseId;
import com.formai.api.planning.domain.model.valueobjects.AssignedLoad;
import com.formai.api.planning.domain.model.aggregates.ClientPlan;
import com.formai.api.planning.domain.model.entities.Assignment;
import com.formai.api.planning.domain.model.valueobjects.AssignmentPeriod;
import com.formai.api.planning.domain.model.valueobjects.ClientId;
import com.formai.api.planning.domain.model.valueobjects.ClientPlanId;
import com.formai.api.planning.domain.model.valueobjects.RoutineId;
import com.formai.api.planning.domain.model.valueobjects.TrainingDays;
import com.formai.api.planning.infrastructure.persistence.entities.AssignmentEmbeddable;
import com.formai.api.planning.infrastructure.persistence.entities.ClientPlanJpaEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Mapper(componentModel = "spring")
public interface ClientPlanJpaMapper {

    ObjectMapper JSON = new ObjectMapper();
    TypeReference<List<AssignedLoadJson>> LOADS = new TypeReference<>() { };

    record AssignedLoadJson(int sessionOrder, UUID exerciseId, BigDecimal targetLoadKg) { }

    ClientPlanJpaEntity toEntity(ClientPlan clientPlan);

    ClientPlan toDomain(ClientPlanJpaEntity entity);

    @Mapping(target = "startDate", source = "period.startDate")
    @Mapping(target = "endDate", source = "period.endDate")
    @Mapping(target = "loadsJson", source = "loads")
    AssignmentEmbeddable toEmbeddable(Assignment assignment);

    @Mapping(target = "period", source = ".", qualifiedByName = "toPeriod")
    @Mapping(target = "loads", source = "loadsJson")
    Assignment toAssignment(AssignmentEmbeddable embeddable);

    default String writeLoads(List<AssignedLoad> loads) {
        var json = (loads == null ? List.<AssignedLoad>of() : loads).stream()
                .map(load -> new AssignedLoadJson(load.sessionOrder(), load.exerciseId().value(),
                        load.targetLoadKg()))
                .toList();
        try {
            return JSON.writeValueAsString(json);
        } catch (JsonProcessingException e) {
            throw new RoutineSessionsStorageException("Could not serialize the assignment loads", e);
        }
    }

    default List<AssignedLoad> readLoads(String loadsJson) {
        if (loadsJson == null || loadsJson.isBlank()) {
            return List.of();
        }
        try {
            return JSON.readValue(loadsJson, LOADS).stream()
                    .map(load -> new AssignedLoad(load.sessionOrder(),
                            new ExerciseId(load.exerciseId()), load.targetLoadKg()))
                    .toList();
        } catch (JsonProcessingException e) {
            throw new RoutineSessionsStorageException("Could not read the stored assignment loads", e);
        }
    }

    default String map(AssignmentNote note) {
        return note == null ? null : note.value();
    }

    default AssignmentNote mapAssignmentNote(String value) {
        return value == null || value.isBlank() ? null : new AssignmentNote(value);
    }

    @Named("toPeriod")
    default AssignmentPeriod toPeriod(AssignmentEmbeddable embeddable) {
        return new AssignmentPeriod(embeddable.getStartDate(), embeddable.getEndDate());
    }

    default String map(TrainingDays trainingDays) {
        return trainingDays == null ? null : String.join(",", trainingDays.names());
    }

    default TrainingDays mapTrainingDays(String value) {
        return value == null ? null : TrainingDays.ofNames(List.of(value.split(",")));
    }

    default UUID map(RoutineId id) {
        return id == null ? null : id.value();
    }

    default RoutineId mapRoutineId(UUID value) {
        return value == null ? null : new RoutineId(value);
    }

    // required by MapStruct: single-field VOs need an explicit converter.
    default UUID map(ClientPlanId id) {
        return id == null ? null : id.value();
    }

    default ClientPlanId mapClientPlanId(UUID value) {
        return value == null ? null : new ClientPlanId(value);
    }

    default UUID map(ClientId clientId) {
        return clientId == null ? null : clientId.value();
    }

    default ClientId mapClientId(UUID value) {
        return value == null ? null : new ClientId(value);
    }
}
