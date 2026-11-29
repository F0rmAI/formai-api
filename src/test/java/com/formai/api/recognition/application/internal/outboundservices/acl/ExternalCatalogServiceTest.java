package com.formai.api.recognition.application.internal.outboundservices.acl;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.formai.api.catalog.interfaces.acl.CatalogContextFacade;
import com.formai.api.recognition.domain.model.valueobjects.MachineId;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

@ExtendWith(MockitoExtension.class)
/**
 * ExternalCatalogServiceTest verifies the context contract.
 *
 * @author Gonzalo Quedena
 */
class ExternalCatalogServiceTest {
    @Mock CatalogContextFacade facade;
    @InjectMocks ExternalCatalogService service;

    @Test
    void delegatesPublishedMachine() {
        var id = new MachineId(UUID.randomUUID());
        when(facade.isMachinePublished(id.value())).thenReturn(true);
        assertThat(service.isMachinePublished(id)).isTrue();
        verify(facade).isMachinePublished(id.value());
    }

    @Test
    void rejectsUnpublishedMachine() {
        assertThat(service.isMachinePublished(new MachineId(UUID.randomUUID()))).isFalse();
    }
}
