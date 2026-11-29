package com.formai.api.recognition.interfaces.rest;

import static com.formai.api.recognition.RecognitionTestData.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.formai.api.recognition.domain.exceptions.MachineNotRecognizableException;
import com.formai.api.recognition.domain.model.aggregates.RecognitionAttempt;
import com.formai.api.recognition.domain.model.commands.SelectMachineManuallyCommand;
import com.formai.api.recognition.domain.services.RecognitionAttemptCommandService;
import com.formai.api.recognition.domain.services.RecognizableMachineQueryService;
import com.formai.api.recognition.interfaces.rest.transform.RecognitionAttemptAssembler;
import com.formai.api.shared.config.JwtAuthenticationFilter;
import com.formai.api.shared.config.SecurityConfig;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

@WebMvcTest(ManualSelectionsController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, RecognitionAttemptAssembler.class})
@TestPropertySource(properties = "formai.jwt.secret=test-secret-only-for-wiring-not-a-real-value")
/**
 * ManualSelectionsControllerTest verifies the context contract.
 *
 * @author Gonzalo Quedena
 */
class ManualSelectionsControllerTest {
    @Autowired MockMvc mvc;
    @MockitoBean RecognitionAttemptCommandService commands;
    @MockitoBean RecognizableMachineQueryService machines;
    private static final String BODY = "{\"machineId\":\"" + MACHINE_ID.value() + "\"}";

    @Test
    void clientSelectsPublishedMachine() throws Exception {
        when(commands.handle(new SelectMachineManuallyCommand(CLIENT_ID, MACHINE_ID)))
                .thenReturn(
                        Optional.of(
                                RecognitionAttempt.fromManualSelection(
                                        new SelectMachineManuallyCommand(CLIENT_ID, MACHINE_ID))));
        mvc.perform(
                        post("/api/v1/manual-selections")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(BODY)
                                .with(user(CLIENT_ID.value().toString()).roles("CLIENT")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.result").value("MANUALLY_SELECTED"));
    }

    @Test
    void retiredMachineReturns422() throws Exception {
        when(commands.handle(any(SelectMachineManuallyCommand.class)))
                .thenThrow(new MachineNotRecognizableException());
        mvc.perform(
                        post("/api/v1/manual-selections")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(BODY)
                                .with(user(CLIENT_ID.value().toString()).roles("CLIENT")))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void trainerCannotSelect() throws Exception {
        mvc.perform(
                        post("/api/v1/manual-selections")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(BODY)
                                .with(user(CLIENT_ID.value().toString()).roles("TRAINER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void missingMachineIdIs400() throws Exception {
        mvc.perform(
                        post("/api/v1/manual-selections")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}")
                                .with(user(CLIENT_ID.value().toString()).roles("CLIENT")))
                .andExpect(status().isBadRequest());
    }
}
