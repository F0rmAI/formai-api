package com.formai.api.catalog.application.internal.commandservices;

import com.formai.api.catalog.domain.exceptions.MachineNotFoundException;
import com.formai.api.catalog.domain.model.aggregates.*;
import com.formai.api.catalog.domain.model.commands.RecordGuideViewCommand;
import com.formai.api.catalog.domain.repositories.*;
import com.formai.api.catalog.domain.services.GuideViewCommandService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@Transactional
public class GuideViewCommandServiceImpl implements GuideViewCommandService {
    private final GuideViewRepository views;
    private final MachineRepository machines;

    public GuideViewCommandServiceImpl(GuideViewRepository views, MachineRepository machines) {
        this.views = views;
        this.machines = machines;
    }

    public Optional<GuideView> handle(RecordGuideViewCommand command) {
        machines.findById(command.machineId())
                .filter(Machine::isPublished)
                .orElseThrow(MachineNotFoundException::new);
        return Optional.of(views.save(GuideView.record(command)));
    }
}
