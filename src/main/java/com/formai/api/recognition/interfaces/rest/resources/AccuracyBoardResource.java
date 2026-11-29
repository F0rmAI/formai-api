package com.formai.api.recognition.interfaces.rest.resources;

import java.math.BigDecimal;
import java.util.*;

public record AccuracyBoardResource(
        Integer activeVersion,
        BigDecimal topOneAccuracy,
        BigDecimal topThreeAccuracy,
        int recognizableMachines,
        List<MachineAccuracyReportResource> machines) {}
