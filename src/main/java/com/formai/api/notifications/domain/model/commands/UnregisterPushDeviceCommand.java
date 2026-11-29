package com.formai.api.notifications.domain.model.commands;

public record UnregisterPushDeviceCommand(String holderId, String token) { }
