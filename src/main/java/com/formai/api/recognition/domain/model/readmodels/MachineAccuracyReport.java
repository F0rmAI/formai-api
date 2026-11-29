package com.formai.api.recognition.domain.model.readmodels;

import com.formai.api.recognition.domain.model.valueobjects.*;

import java.math.BigDecimal;
import java.util.*;

public record MachineAccuracyReport(
        MachineId machineId,
        String machineName,
        String muscleGroup,
        int recognitions,
        BigDecimal hitRate,
        int corrections,
        boolean improvementCandidate,
        String suggestedAction) {}
