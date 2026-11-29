package com.formai.api.catalog.domain.model.commands;

import com.formai.api.catalog.domain.model.valueobjects.CommonMistake;
import com.formai.api.catalog.domain.model.valueobjects.GuideAnimation;
import com.formai.api.catalog.domain.model.valueobjects.KeyStep;
import com.formai.api.catalog.domain.model.valueobjects.MachineName;
import com.formai.api.catalog.domain.model.valueobjects.MuscleGroup;
import com.formai.api.catalog.domain.model.valueobjects.ReferencePhoto;

import java.util.List;

/**
 * RegisterMachineCommand for the catalog context.
 *
 * @author Gonzalo Quedena
 */
public record RegisterMachineCommand(
        MachineName name,
        MuscleGroup muscleGroup,
        List<ReferencePhoto> referencePhotos,
        GuideAnimation animation,
        List<KeyStep> keySteps,
        List<CommonMistake> commonMistakes) {}
