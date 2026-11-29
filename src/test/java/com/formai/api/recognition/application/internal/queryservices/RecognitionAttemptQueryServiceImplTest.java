package com.formai.api.recognition.application.internal.queryservices;

import static com.formai.api.recognition.RecognitionTestData.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.formai.api.recognition.domain.model.queries.GetRecognitionAttemptByIdQuery;
import com.formai.api.recognition.domain.repositories.RecognitionAttemptRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@ExtendWith(MockitoExtension.class)
/**
 * RecognitionAttemptQueryServiceImplTest verifies the context contract.
 *
 * @author Gonzalo Quedena
 */
class RecognitionAttemptQueryServiceImplTest {
    @Mock RecognitionAttemptRepository repository;

    @Mock
    com.formai.api.recognition.application.internal.outboundservices.acl.ExternalClientsService
            clients;

    @Mock
    com.formai.api.recognition.application.internal.outboundservices.acl.ExternalCatalogService
            catalog;

    @Mock com.formai.api.recognition.domain.repositories.RecognizableMachineRepository machines;
    @Mock com.formai.api.recognition.domain.services.RecognizableMachineQueryService recognizable;
    @Mock com.formai.api.recognition.domain.repositories.RecognitionModelRepository models;
    @InjectMocks RecognitionAttemptQueryServiceImpl service;

    @Test
    void returnsExisting() {
        var value = attempt();
        var id = value.getId();
        when(repository.findByIdAndClientId(id, CLIENT_ID)).thenReturn(Optional.of(value));
        assertThat(service.handle(new GetRecognitionAttemptByIdQuery(id, CLIENT_ID)))
                .containsSame(value);
    }

    @Test
    void returnsEmptyForMissing() {
        assertThat(service.handle(new GetRecognitionAttemptByIdQuery(attempt().getId(), CLIENT_ID)))
                .isEmpty();
    }

    private static final com.formai.api.recognition.domain.model.valueobjects.ReportPeriod PERIOD =
            new com.formai.api.recognition.domain.model.valueobjects.ReportPeriod(
                    LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31));

    @Test
    void trainerWithNoClientsNeverReadsGlobalActivity() {
        when(clients.fetchClientIdsOfTrainer("trainer")).thenReturn(List.of());
        assertThat(
                        service.handle(
                                new com.formai.api.recognition.domain.model.queries
                                        .GetMachineUsageReportQuery("trainer", PERIOD)))
                .isEmpty();
        verifyNoInteractions(repository, catalog, machines, recognizable, models);
    }

    @Test
    void usageScopesBothTalliesAndViewsAndIncludesViewOnlyRetiredMachines() {
        var current = machine();
        current.markUnstable();
        var retired =
                com.formai.api.recognition.domain.model.aggregates.RecognizableMachine.syncFrom(
                        new com.formai.api.recognition.domain.model.commands
                                .SyncRecognizableMachineCommand(
                                OTHER_MACHINE_ID, "Retirada", "Piernas", false));
        when(clients.fetchClientIdsOfTrainer("trainer")).thenReturn(List.of(CLIENT_ID));
        when(recognizable.handle(
                        any(
                                com.formai.api.recognition.domain.model.queries
                                        .GetRecognizableMachinesQuery.class)))
                .thenReturn(List.of(current));
        when(repository.tallyByMachine(List.of(CLIENT_ID), PERIOD))
                .thenReturn(
                        List.of(
                                new com.formai.api.recognition.domain.model.readmodels
                                        .RecognitionTally(MACHINE_ID, 3, 1, 1)));
        when(catalog.fetchGuideViewCounts(List.of(), List.of(CLIENT_ID), PERIOD))
                .thenReturn(
                        List.of(
                                new com.formai.api.recognition.domain.model.readmodels
                                        .GuideViewTally(OTHER_MACHINE_ID, 2)));
        when(machines.findAllByIds(anyList())).thenReturn(List.of(current, retired));
        var rows =
                service.handle(
                        new com.formai.api.recognition.domain.model.queries
                                .GetMachineUsageReportQuery("trainer", PERIOD));
        assertThat(rows).hasSize(2);
        assertThat(rows)
                .filteredOn(r -> r.machineId().equals(MACHINE_ID))
                .singleElement()
                .satisfies(
                        r -> {
                            assertThat(r.recognitions()).isEqualTo(3);
                            assertThat(r.stability().name()).isEqualTo("UNSTABLE");
                        });
        assertThat(rows)
                .filteredOn(r -> r.machineId().equals(OTHER_MACHINE_ID))
                .singleElement()
                .satisfies(
                        r -> {
                            assertThat(r.recognitions()).isZero();
                            assertThat(r.guideViews()).isEqualTo(2);
                        });
        verify(repository, never()).tallyAllByMachine(any());
    }

    @Test
    void accuracyUsesFeedbackAndOnlyFlagsBelowEighty() {
        var other =
                com.formai.api.recognition.domain.model.aggregates.RecognizableMachine.syncFrom(
                        new com.formai.api.recognition.domain.model.commands
                                .SyncRecognizableMachineCommand(
                                OTHER_MACHINE_ID, "Otra", "Piernas", true));
        when(recognizable.handle(
                        any(
                                com.formai.api.recognition.domain.model.queries
                                        .GetRecognizableMachinesQuery.class)))
                .thenReturn(List.of(machine(), other));
        when(repository.tallyAllByMachine(PERIOD))
                .thenReturn(
                        List.of(
                                new com.formai.api.recognition.domain.model.readmodels
                                        .RecognitionTally(MACHINE_ID, 10, 8, 2),
                                new com.formai.api.recognition.domain.model.readmodels
                                        .RecognitionTally(OTHER_MACHINE_ID, 10, 7, 3)));
        when(models.findById(
                        com.formai.api.recognition.domain.model.aggregates.RecognitionModel
                                .DEFAULT_ID))
                .thenReturn(Optional.of(model()));
        var board =
                service.handle(
                        new com.formai.api.recognition.domain.model.queries
                                .GetMachineAccuracyReportQuery(PERIOD));
        assertThat(board.recognizableMachines()).isEqualTo(2);
        assertThat(board.machines())
                .filteredOn(r -> r.machineId().equals(MACHINE_ID))
                .singleElement()
                .satisfies(
                        r -> {
                            assertThat(r.hitRate()).isEqualByComparingTo("80");
                            assertThat(r.improvementCandidate()).isFalse();
                        });
        assertThat(board.machines())
                .filteredOn(r -> r.machineId().equals(OTHER_MACHINE_ID))
                .singleElement()
                .satisfies(
                        r -> {
                            assertThat(r.hitRate()).isEqualByComparingTo("70");
                            assertThat(r.improvementCandidate()).isTrue();
                            assertThat(r.suggestedAction()).contains("reentrenar");
                        });
        verifyNoInteractions(clients, catalog);
    }

    @Test
    void machineWithoutFeedbackHasNoMeasuredRateOrImprovementFlag() {
        when(recognizable.handle(
                        any(
                                com.formai.api.recognition.domain.model.queries
                                        .GetRecognizableMachinesQuery.class)))
                .thenReturn(List.of(machine()));
        var board =
                service.handle(
                        new com.formai.api.recognition.domain.model.queries
                                .GetMachineAccuracyReportQuery(PERIOD));
        assertThat(board.machines()).isEmpty();
        assertThat(board.recognizableMachines()).isEqualTo(1);
    }

    @Test
    void unconfirmedAttemptIsNotCountedAsAConfirmedHit() {
        when(recognizable.handle(
                        any(
                                com.formai.api.recognition.domain.model.queries
                                        .GetRecognizableMachinesQuery.class)))
                .thenReturn(List.of(machine()));
        when(repository.tallyAllByMachine(PERIOD))
                .thenReturn(
                        List.of(
                                new com.formai.api.recognition.domain.model.readmodels
                                        .RecognitionTally(MACHINE_ID, 5, 0, 0)));
        var board =
                service.handle(
                        new com.formai.api.recognition.domain.model.queries
                                .GetMachineAccuracyReportQuery(PERIOD));
        assertThat(board.machines())
                .singleElement()
                .satisfies(
                        r -> {
                            assertThat(r.hitRate()).isEqualByComparingTo("0");
                            assertThat(r.improvementCandidate()).isTrue();
                        });
    }
}
