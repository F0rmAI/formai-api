package com.formai.api.catalog.domain.model.aggregates;

import com.formai.api.catalog.domain.model.commands.RecordGuideViewCommand;
import com.formai.api.catalog.domain.model.valueobjects.*;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public class GuideView {
    private GuideViewId id;
    private MachineId machineId;
    private ClientId clientId;
    private Instant viewedAt;

    public static GuideView record(RecordGuideViewCommand command) {
        var view = new GuideView();
        view.id = new GuideViewId(UUID.randomUUID());
        view.machineId = Objects.requireNonNull(command.machineId());
        view.clientId = Objects.requireNonNull(command.clientId());
        view.viewedAt = Instant.now();
        return view;
    }

    public GuideViewId getId() {
        return id;
    }

    public void setId(GuideViewId value) {
        id = value;
    }

    public MachineId getMachineId() {
        return machineId;
    }

    public void setMachineId(MachineId value) {
        machineId = value;
    }

    public ClientId getClientId() {
        return clientId;
    }

    public void setClientId(ClientId value) {
        clientId = value;
    }

    public Instant getViewedAt() {
        return viewedAt;
    }

    public void setViewedAt(Instant value) {
        viewedAt = value;
    }
}
