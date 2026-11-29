package com.formai.api.recognition.domain.model.readmodels;

import com.formai.api.recognition.domain.model.valueobjects.*;

import java.util.*;

public record RecognitionTally(
        MachineId machineId, int recognitions, int confirmedHits, int corrections) {}
