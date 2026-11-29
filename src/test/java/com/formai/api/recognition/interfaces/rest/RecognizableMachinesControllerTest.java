package com.formai.api.recognition.interfaces.rest;

import static com.formai.api.recognition.RecognitionTestData.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.formai.api.recognition.domain.model.queries.GetRecognizableMachinesQuery;
import com.formai.api.recognition.domain.services.RecognizableMachineQueryService;
import com.formai.api.recognition.interfaces.rest.transform.RecognizableMachineAssembler;
import com.formai.api.shared.config.JwtAuthenticationFilter;
import com.formai.api.shared.config.SecurityConfig;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

@WebMvcTest(RecognizableMachinesController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, RecognizableMachineAssembler.class})
@TestPropertySource(properties = "formai.jwt.secret=test-secret-only-for-wiring-not-a-real-value")
/**
 * RecognizableMachinesControllerTest verifies the context contract.
 *
 * @author Gonzalo Quedena
 */
class RecognizableMachinesControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean RecognizableMachineQueryService queries;

    @MockitoBean
    com.formai.api.recognition.domain.services.RecognizableMachineCommandService commands;

    @Test
    void clientSeesAvailableCatalog() throws Exception {
        when(queries.handle(new GetRecognizableMachinesQuery(true))).thenReturn(List.of(machine()));
        mvc.perform(
                        get("/api/v1/recognizable-machines")
                                .with(user(CLIENT_ID.value().toString()).roles("CLIENT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].machineId").value(MACHINE_ID.value().toString()));
    }

    @Test
    void adminCannotListAsClient() throws Exception {
        mvc.perform(
                        get("/api/v1/recognizable-machines")
                                .with(user(CLIENT_ID.value().toString()).roles("ADMINISTRATOR")))
                .andExpect(status().isForbidden());
    }

    @Test
    void trainerCanReadLinkCatalog() throws Exception {
        when(queries.handle(any())).thenReturn(List.of(machine()));
        mvc.perform(
                        get("/api/v1/recognizable-machines")
                                .with(user(CLIENT_ID.value().toString()).roles("TRAINER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].stability").value("STABLE"));
    }

    @Test
    void trainerAndAdminCanMarkInstabilityButClientCannot() throws Exception {
        var m = machine();
        m.markUnstable();
        when(commands.handle(
                        any(
                                com.formai.api.recognition.domain.model.commands
                                        .MarkMachineUnstableCommand.class)))
                .thenReturn(Optional.of(m));
        var url = "/api/v1/recognizable-machines/" + MACHINE_ID.value() + "/instability-flags";
        for (var role : List.of("TRAINER", "ADMINISTRATOR"))
            mvc.perform(post(url).with(user(CLIENT_ID.value().toString()).roles(role)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.stability").value("UNSTABLE"));
        mvc.perform(post(url).with(user(CLIENT_ID.value().toString()).roles("CLIENT")))
                .andExpect(status().isForbidden());
    }
}
