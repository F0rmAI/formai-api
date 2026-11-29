package com.formai.api.recognition.interfaces.rest.resources;

import java.util.*;

public record MachineUsageReportResource(
        UUID machineId,
        String machineName,
        String muscleGroup,
        int recognitions,
        int guideViews,
        String stability) {}
