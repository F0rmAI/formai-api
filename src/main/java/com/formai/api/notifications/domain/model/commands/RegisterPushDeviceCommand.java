package com.formai.api.notifications.domain.model.commands;

public record RegisterPushDeviceCommand(String holderId, String token) { }
