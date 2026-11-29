package com.formai.api.tracking.interfaces.rest.transform;

import com.formai.api.tracking.domain.model.aggregates.WorkoutSession;
import com.formai.api.tracking.domain.model.valueobjects.ExerciseId;
import com.formai.api.tracking.domain.model.valueobjects.ExerciseToPerform;
import com.formai.api.tracking.domain.model.valueobjects.RoutineId;
import com.formai.api.tracking.domain.model.valueobjects.TodayPlan;
import com.formai.api.tracking.interfaces.rest.resources.ActiveRoutineResource;
import com.formai.api.tracking.interfaces.rest.resources.ExerciseToPerformResource;
import com.formai.api.tracking.interfaces.rest.resources.RoutineDayResource;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.time.DayOfWeek;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Mapper(componentModel = "spring")
public abstract class ActiveRoutineAssembler {
    @org.springframework.beans.factory.annotation.Autowired
    protected com.formai.api.tracking.application.internal.outboundservices.acl.ExternalPlanningService planning;


    @Mapping(target = "routineId", source = "routine.routineId")
    @Mapping(target = "routineName", source = "routine.routineName")
    @Mapping(target = "version", source = "routine.version")
    @Mapping(target = "startDate", source = "routine.startDate")
    @Mapping(target = "trainingDays", source = "routine.trainingDays")
    @Mapping(target = "trainerNote", source = "routine.trainerNote")
    @Mapping(target = "sessions", expression = "java(sessions(plan, links))")
    @Mapping(target = "todaySessionOrder", source = "todaySession", qualifiedByName = "todaySessionOrder")
    @Mapping(target = "todayWorkoutSessionId", source = "todaySession", qualifiedByName = "todayWorkoutSessionId")
    public abstract ActiveRoutineResource toResource(TodayPlan plan, @org.mapstruct.Context java.util.Map<UUID, UUID> links);

    @Mapping(target = "machineId", expression = "java(links.get(exercise.exerciseId().value()))")
    public abstract ExerciseToPerformResource toResource(ExerciseToPerform exercise, @org.mapstruct.Context java.util.Map<UUID, UUID> links);

    public ActiveRoutineResource toResource(TodayPlan plan) {
        var ids = plan.routine().getDays().stream().flatMap(d -> d.exercises().stream()).map(e -> e.exerciseId().value()).distinct().toList();
        return toResource(plan, planning.fetchExerciseMachineLinks(ids));
    }

    public List<RoutineDayResource> sessions(TodayPlan plan, java.util.Map<UUID, UUID> links) {
        return plan.routine().getDays().stream()
                .map(day -> {
                    var last = Optional.ofNullable(plan.lastSessionByDay().get(day.order()));
                    return new RoutineDayResource(day.order(), day.label(),
                            day.exercises().stream().map(e -> toResource(e, links)).toList(),
                            last.map(WorkoutSession::getScheduledFor).orElse(null),
                            last.map(session -> session.getStatus().name()).orElse(null));
                })
                .toList();
    }

    @Named("todaySessionOrder")
    public Integer todaySessionOrder(Optional<WorkoutSession> todaySession) {
        return todaySession.map(WorkoutSession::getDayOrder).orElse(null);
    }

    @Named("todayWorkoutSessionId")
    public UUID todayWorkoutSessionId(Optional<WorkoutSession> todaySession) {
        return todaySession.map(session -> session.getId().value()).orElse(null);
    }

    // Monday first, as java.time.DayOfWeek declares them.
    public List<String> map(Set<DayOfWeek> trainingDays) {
        return trainingDays == null ? null : trainingDays.stream().sorted().map(DayOfWeek::name).toList();
    }

    // required by MapStruct: single-field VOs need an explicit converter.
    public UUID map(RoutineId routineId) {
        return routineId == null ? null : routineId.value();
    }

    public UUID map(ExerciseId exerciseId) {
        return exerciseId == null ? null : exerciseId.value();
    }
}
