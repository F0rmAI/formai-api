package com.formai.api.catalog.domain.model.commands;

import com.formai.api.catalog.domain.model.valueobjects.CommonMistake;
import com.formai.api.catalog.domain.model.valueobjects.GuideAnimation;
import com.formai.api.catalog.domain.model.valueobjects.KeyStep;
import com.formai.api.catalog.domain.model.valueobjects.MachineId;

import java.util.List;
import java.util.Optional;

/**
 * UpdateUsageGuideCommand for the catalog context.
 *
 * @author Gonzalo Quedena
 */
public record UpdateUsageGuideCommand(
        MachineId machineId,
        Optional<GuideAnimation> animation,
        List<KeyStep> keySteps,
        List<CommonMistake> commonMistakes) {}
