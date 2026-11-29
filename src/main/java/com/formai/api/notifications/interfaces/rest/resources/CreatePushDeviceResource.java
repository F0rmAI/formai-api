package com.formai.api.notifications.interfaces.rest.resources;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreatePushDeviceResource(@NotBlank @Size(max = 200) String token) { }
