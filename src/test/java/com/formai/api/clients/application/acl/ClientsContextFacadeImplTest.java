package com.formai.api.clients.application.acl;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.Test;

import java.util.*;
import java.util.UUID;

class ClientsContextFacadeImplTest {
    @Test
    void resolvesAllTrainerClientIdsAcrossPagesWithoutStatusFiltering() {
        var first = com.formai.api.clients.ClientsTestData.activeClient();
        var second = com.formai.api.clients.ClientsTestData.activeClient();
        second.setId(
                new com.formai.api.clients.domain.model.valueobjects.ClientId(UUID.randomUUID()));
        var queryService = mock(com.formai.api.clients.domain.services.ClientQueryService.class);
        var facade = new ClientsContextFacadeImpl(queryService);
        when(queryService.handle(
                        new com.formai.api.clients.domain.model.queries.GetClientsQuery(
                                "trainer",
                                Optional.empty(),
                                Optional.empty(),
                                new com.formai.api.clients.domain.model.valueobjects.Pagination(
                                        0, 100))))
                .thenReturn(
                        new com.formai.api.clients.domain.model.valueobjects.ClientPage(
                                List.of(first), 0, 100, 101, 2));
        when(queryService.handle(
                        new com.formai.api.clients.domain.model.queries.GetClientsQuery(
                                "trainer",
                                Optional.empty(),
                                Optional.empty(),
                                new com.formai.api.clients.domain.model.valueobjects.Pagination(
                                        1, 100))))
                .thenReturn(
                        new com.formai.api.clients.domain.model.valueobjects.ClientPage(
                                List.of(second), 1, 100, 101, 2));
        assertThat(facade.fetchClientIdsOfTrainer("trainer"))
                .containsExactly(first.getId().value(), second.getId().value());
    }
}
