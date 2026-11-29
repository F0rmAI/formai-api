package com.formai.api.recognition.interfaces.rest.resources;

import java.math.BigDecimal;
import java.util.*;

public record MachineAccuracyReportResource(
        UUID machineId,
        String machineName,
        String muscleGroup,
        int recognitions,
        BigDecimal hitRate,
        int corrections,
        boolean improvementCandidate,
        String suggestedAction) {}
