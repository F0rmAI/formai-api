package com.formai.api.recognition.domain.model.readmodels;

import com.formai.api.recognition.domain.model.valueobjects.*;

import java.util.*;

public record MachineUsageReport(
        MachineId machineId,
        String machineName,
        String muscleGroup,
        int recognitions,
        int guideViews,
        RecognitionStability stability) {}
