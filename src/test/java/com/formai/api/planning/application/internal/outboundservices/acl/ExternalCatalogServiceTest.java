package com.formai.api.planning.application.internal.outboundservices.acl;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.*;
import java.math.BigDecimal;
import java.time.Instant;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import com.formai.api.planning.domain.model.valueobjects.MachineId;
import com.formai.api.catalog.interfaces.acl.CatalogContextFacade;
@ExtendWith(MockitoExtension.class)
class ExternalCatalogServiceTest {
    @Mock CatalogContextFacade facade;@InjectMocks ExternalCatalogService service;
    @Test void delegatesPublishedMachine(){var id=new MachineId(UUID.randomUUID());when(facade.isMachinePublished(id.value())).thenReturn(true);assertThat(service.isMachinePublished(id)).isTrue();verify(facade).isMachinePublished(id.value());}
    @Test void rejectsUnpublishedMachine(){assertThat(service.isMachinePublished(new MachineId(UUID.randomUUID()))).isFalse();}
}
