package com.formai.api.notifications.interfaces.rest;

import com.formai.api.notifications.domain.model.commands.RegisterPushDeviceCommand;
import com.formai.api.notifications.domain.model.commands.UnregisterPushDeviceCommand;
import com.formai.api.notifications.domain.services.PushDeviceCommandService;
import com.formai.api.notifications.interfaces.rest.resources.CreatePushDeviceResource;
import com.formai.api.notifications.interfaces.rest.resources.PushDeviceResource;
import com.formai.api.shared.interfaces.rest.ApiTags;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// The signed-in client's phones for push reminders (FR-019); the holder is the JWT subject.
@Tag(name = ApiTags.REMINDERS, description = ApiTags.REMINDERS_DESCRIPTION)
@RestController
@RequestMapping("/api/v1/push-devices")
public class PushDevicesController {

    private final PushDeviceCommandService pushDeviceCommandService;

    public PushDevicesController(PushDeviceCommandService pushDeviceCommandService) {
        this.pushDeviceCommandService = pushDeviceCommandService;
    }

    @Operation(summary = "Register this phone for push reminders",
            description = "Idempotent: registering a known token again keeps one device, moved to the caller.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "The device is registered",
                    content = @Content(schema = @Schema(implementation = PushDeviceResource.class))),
            @ApiResponse(responseCode = "403", description = "Missing or invalid JWT cookie, or not a client",
                    content = @Content),
            @ApiResponse(responseCode = "422", description = "The token is not an Expo push token",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    @PostMapping
    public ResponseEntity<PushDeviceResource> register(@Valid @RequestBody CreatePushDeviceResource resource,
                                                       Authentication authentication) {
        var device = pushDeviceCommandService.handle(
                        new RegisterPushDeviceCommand(authentication.getName(), resource.token()))
                .orElseThrow(() -> new IllegalStateException("Registering a device should never return empty"));
        return new ResponseEntity<>(new PushDeviceResource(device.getId().value(), device.getRegisteredAt()),
                HttpStatus.CREATED);
    }

    @Operation(summary = "Stop push reminders on this phone", description = "Used on sign-out.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "The device no longer receives reminders",
                    content = @Content),
            @ApiResponse(responseCode = "403", description = "Missing or invalid JWT cookie, or not a client",
                    content = @Content)
    })
    @DeleteMapping("/{token}")
    public ResponseEntity<Void> unregister(@PathVariable String token, Authentication authentication) {
        pushDeviceCommandService.handle(new UnregisterPushDeviceCommand(authentication.getName(), token));
        return ResponseEntity.noContent().build();
    }
}
