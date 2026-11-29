package com.formai.api.shared.contracts.catalog;

import java.time.LocalDate;
import java.util.*;

public record GuideViewCountRequest(
        List<UUID> machineIds, List<UUID> clientIds, LocalDate from, LocalDate to) {}
