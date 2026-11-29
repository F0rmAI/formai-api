package com.formai.api.recognition.domain.model.readmodels;

import com.formai.api.recognition.domain.model.valueobjects.*;

import java.util.*;

public record AccuracyBoard(
        com.formai.api.recognition.domain.model.aggregates.RecognitionModel model,
        int recognizableMachines,
        List<MachineAccuracyReport> machines) {}
