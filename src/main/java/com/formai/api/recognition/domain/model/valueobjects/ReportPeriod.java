package com.formai.api.recognition.domain.model.valueobjects;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

public record ReportPeriod(LocalDate from, LocalDate to) {
    public ReportPeriod {
        if (from == null || to == null || from.isAfter(to) || to.equals(LocalDate.MAX))
            throw new IllegalArgumentException("Invalid report period");
    }

    public Instant start() {
        return from.atStartOfDay(ZoneOffset.UTC).toInstant();
    }

    public Instant endExclusive() {
        return to.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();
    }
}
