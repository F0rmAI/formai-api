package com.formai.api.recognition.domain.model.queries;

import com.formai.api.recognition.domain.model.valueobjects.*;

import java.util.*;

public record GetMachineUsageReportQuery(String holderId, ReportPeriod period) {}
