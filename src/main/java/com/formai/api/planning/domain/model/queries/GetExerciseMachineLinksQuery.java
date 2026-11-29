package com.formai.api.planning.domain.model.queries;

import com.formai.api.planning.domain.model.valueobjects.ExerciseId;

import java.util.List;

public record GetExerciseMachineLinksQuery(List<ExerciseId> exerciseIds) {}
