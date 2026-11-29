package com.formai.api.planning.application.internal.commandservices;

import com.formai.api.planning.application.internal.outboundservices.acl.ExternalClientsService;
import com.formai.api.planning.domain.exceptions.AssigneeNotFoundException;
import com.formai.api.planning.domain.exceptions.AssignmentNotFoundException;
import com.formai.api.planning.domain.exceptions.ClientAccessDeniedException;
import com.formai.api.planning.domain.exceptions.ClientNotAssignableException;
import com.formai.api.planning.domain.exceptions.RoutineNotFoundException;
import com.formai.api.planning.domain.model.aggregates.ClientPlan;
import com.formai.api.planning.domain.model.commands.AssignRoutineCommand;
import com.formai.api.planning.domain.model.commands.CloseAssignmentCommand;
import com.formai.api.planning.domain.model.commands.PersonalizeAssignmentCommand;
import com.formai.api.planning.domain.model.commands.TransferClientPlanCommand;
import com.formai.api.planning.domain.model.entities.Assignment;
import com.formai.api.planning.domain.model.events.AssignmentClosed;
import com.formai.api.planning.domain.model.events.AssignmentPersonalized;
import com.formai.api.planning.domain.model.events.RoutineAssigned;
import com.formai.api.planning.domain.model.valueobjects.ClientId;
import com.formai.api.planning.domain.repositories.ClientPlanRepository;
import com.formai.api.planning.domain.repositories.RoutineRepository;
import com.formai.api.planning.domain.services.ClientPlanCommandService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class ClientPlanCommandServiceImpl implements ClientPlanCommandService {

    private final ClientPlanRepository clientPlanRepository;
    private final RoutineRepository routineRepository;
    private final ExternalClientsService externalClientsService;
    private final ApplicationEventPublisher eventPublisher;

    public ClientPlanCommandServiceImpl(ClientPlanRepository clientPlanRepository,
                                        RoutineRepository routineRepository,
                                        ExternalClientsService externalClientsService,
                                        ApplicationEventPublisher eventPublisher) {
        this.clientPlanRepository = clientPlanRepository;
        this.routineRepository = routineRepository;
        this.externalClientsService = externalClientsService;
        this.eventPublisher = eventPublisher;
    }

    @Override
    @Transactional
    public Optional<ClientPlan> handle(AssignRoutineCommand command) {
        var routine = routineRepository.findByIdAndHolderId(command.routineId(), command.holderId())
                .orElseThrow(RoutineNotFoundException::new);
        routine.ensureFits(command.trainingDays());
        Assignment.validateLoads(command.loads(), routine.currentVersion());
        var isActive = externalClientsService.isActiveClientOfTrainer(command.clientId(), command.holderId())
                .orElseThrow(AssigneeNotFoundException::new);
        if (!isActive) {
            throw new ClientNotAssignableException();
        }
        var plan = clientPlanRepository.findByClientId(command.clientId())
                .orElseGet(() -> ClientPlan.startFor(command.clientId(), command.holderId()));
        var previous = plan.currentAssignment();
        plan.assign(command);
        var saved = clientPlanRepository.save(plan);

        previous.ifPresent(closed -> publishClosed(command.clientId(), closed));
        eventPublisher.publishEvent(new RoutineAssigned(command.clientId().value(), command.routineId().value(),
                command.startDate()));
        return Optional.of(saved);
    }

    // Only the trainer's own client (403 otherwise, as when reading the plan) with a current assignment.
    @Override
    @Transactional
    public Optional<ClientPlan> handle(PersonalizeAssignmentCommand command) {
        if (externalClientsService.isActiveClientOfTrainer(command.clientId(), command.holderId()).isEmpty()) {
            throw new ClientAccessDeniedException();
        }
        var plan = clientPlanRepository.findByClientIdAndHolderId(command.clientId(), command.holderId())
                .orElseThrow(AssignmentNotFoundException::new);
        var current = plan.currentAssignment().orElseThrow(AssignmentNotFoundException::new);
        var routine = routineRepository.findById(current.getRoutineId())
                .orElseThrow(RoutineNotFoundException::new);
        plan.personalizeCurrentAssignment(command, routine.currentVersion());
        var saved = clientPlanRepository.save(plan);
        eventPublisher.publishEvent(new AssignmentPersonalized(command.clientId().value(),
                current.getRoutineId().value()));
        return Optional.of(saved);
    }

    @Override
    @Transactional
    public void handle(CloseAssignmentCommand command) {
        clientPlanRepository.findByClientId(command.clientId()).ifPresent(plan -> {
            var current = plan.currentAssignment();
            plan.closeCurrentAssignment(command.endDate());
            clientPlanRepository.save(plan);
            current.ifPresent(closed -> publishClosed(command.clientId(), closed));
        });
    }

    @Override
    @Transactional
    public void handle(TransferClientPlanCommand command) {
        clientPlanRepository.findByClientId(command.clientId()).ifPresent(plan -> {
            var current = plan.currentAssignment();
            plan.transferTo(command);
            clientPlanRepository.save(plan);
            current.ifPresent(closed -> publishClosed(command.clientId(), closed));
        });
    }

    private void publishClosed(ClientId clientId, Assignment closed) {
        eventPublisher.publishEvent(new AssignmentClosed(clientId.value(), closed.getRoutineId().value(),
                closed.getPeriod().endDate()));
    }
}
