package com.formai.api.catalog.application.internal.commandservices;

import static com.formai.api.catalog.CatalogTestData.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.formai.api.catalog.domain.exceptions.MachineNotFoundException;
import com.formai.api.catalog.domain.model.commands.RecordGuideViewCommand;
import com.formai.api.catalog.domain.model.valueobjects.ClientId;
import com.formai.api.catalog.domain.repositories.*;

import org.junit.jupiter.api.*;

import java.util.*;

class GuideViewCommandServiceImplTest {
    MachineRepository machines = mock(MachineRepository.class);
    GuideViewRepository views = mock(GuideViewRepository.class);
    GuideViewCommandServiceImpl service = new GuideViewCommandServiceImpl(views, machines);
    RecordGuideViewCommand command =
            new RecordGuideViewCommand(MACHINE_ID, new ClientId(UUID.randomUUID()));

    @Test
    void recordsPublishedGuideForAuthenticatedClient() {
        when(machines.findById(MACHINE_ID)).thenReturn(Optional.of(published()));
        when(views.save(any())).thenAnswer(i -> i.getArgument(0));
        var view = service.handle(command).orElseThrow();
        assertThat(view.getClientId()).isEqualTo(command.clientId());
        assertThat(view.getMachineId()).isEqualTo(MACHINE_ID);
        assertThat(view.getViewedAt()).isNotNull();
        assertThat(view.getId()).isNotNull();
    }

    @Test
    void unpublishedGuideCannotBeCounted() {
        when(machines.findById(MACHINE_ID)).thenReturn(Optional.of(machine()));
        assertThatThrownBy(() -> service.handle(command))
                .isInstanceOf(MachineNotFoundException.class);
        verifyNoInteractions(views);
    }

    @Test
    void missingGuideCannotBeCounted() {
        assertThatThrownBy(() -> service.handle(command))
                .isInstanceOf(MachineNotFoundException.class);
        verifyNoInteractions(views);
    }
}
