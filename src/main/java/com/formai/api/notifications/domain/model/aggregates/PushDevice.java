package com.formai.api.notifications.domain.model.aggregates;

import com.formai.api.notifications.domain.exceptions.InvalidPushTokenException;
import com.formai.api.notifications.domain.model.commands.RegisterPushDeviceCommand;
import com.formai.api.notifications.domain.model.valueobjects.PushDeviceId;

import java.time.Instant;
import java.util.UUID;
import java.util.regex.Pattern;

// A phone that receives a client's push reminders through Expo's push service. The token is unique:
// when another account signs in on the same phone, the device moves to that account.
public class PushDevice {

    private static final Pattern EXPO_TOKEN = Pattern.compile("^Expo(nent)?PushToken\\[[^\\]\\s]{1,180}]$");

    private PushDeviceId id;
    private String holderId;
    private String token;
    private Instant registeredAt;

    // public: required by MapStruct, which generates its mapper impl in a different package.
    public PushDevice() {
    }

    public static PushDevice register(RegisterPushDeviceCommand command, Instant now) {
        if (command.token() == null || !EXPO_TOKEN.matcher(command.token()).matches()) {
            throw new InvalidPushTokenException();
        }
        var device = new PushDevice();
        device.id = new PushDeviceId(UUID.randomUUID());
        device.holderId = command.holderId();
        device.token = command.token();
        device.registeredAt = now;
        return device;
    }

    public boolean belongsTo(String holderId) {
        return this.holderId.equals(holderId);
    }

    public void moveTo(String holderId, Instant now) {
        this.holderId = holderId;
        this.registeredAt = now;
    }

    public PushDeviceId getId() {
        return id;
    }

    public String getHolderId() {
        return holderId;
    }

    public String getToken() {
        return token;
    }

    public Instant getRegisteredAt() {
        return registeredAt;
    }

    public void setId(PushDeviceId id) {
        this.id = id;
    }

    public void setHolderId(String holderId) {
        this.holderId = holderId;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public void setRegisteredAt(Instant registeredAt) {
        this.registeredAt = registeredAt;
    }
}
