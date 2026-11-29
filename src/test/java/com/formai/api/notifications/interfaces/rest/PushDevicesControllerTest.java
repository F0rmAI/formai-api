package com.formai.api.notifications.interfaces.rest;

import com.formai.api.notifications.domain.exceptions.InvalidPushTokenException;
import com.formai.api.notifications.domain.model.aggregates.PushDevice;
import com.formai.api.notifications.domain.model.commands.RegisterPushDeviceCommand;
import com.formai.api.notifications.domain.model.commands.UnregisterPushDeviceCommand;
import com.formai.api.notifications.domain.services.PushDeviceCommandService;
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
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.Optional;

import static com.formai.api.notifications.NotificationsTestData.HOLDER_ID;
import static com.formai.api.notifications.NotificationsTestData.NOW;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PushDevicesController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
@TestPropertySource(properties = "formai.jwt.secret=test-secret-only-for-wiring-not-a-real-value")
class PushDevicesControllerTest {

    private static final String TOKEN = "ExponentPushToken[abc123XYZ]";
    private static final RequestPostProcessor CLIENT = user(HOLDER_ID).roles("CLIENT");
    private static final RequestPostProcessor TRAINER = user("trainer").roles("TRAINER");

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    PushDeviceCommandService pushDeviceCommandService;

    @Test
    void shouldRegisterTheSignedInClientsPhone() throws Exception {
        var device = PushDevice.register(new RegisterPushDeviceCommand(HOLDER_ID, TOKEN), NOW);
        when(pushDeviceCommandService.handle(new RegisterPushDeviceCommand(HOLDER_ID, TOKEN)))
                .thenReturn(Optional.of(device));

        mockMvc.perform(post("/api/v1/push-devices").with(CLIENT).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"token\":\"ExponentPushToken[abc123XYZ]\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(device.getId().value().toString()));
    }

    @Test
    void shouldReturn422ForATokenThatIsNotAnExpoPushToken() throws Exception {
        when(pushDeviceCommandService.handle(any(RegisterPushDeviceCommand.class)))
                .thenThrow(new InvalidPushTokenException());

        mockMvc.perform(post("/api/v1/push-devices").with(CLIENT).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"token\":\"abc\"}"))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void shouldReturn400ForABlankToken() throws Exception {
        mockMvc.perform(post("/api/v1/push-devices").with(CLIENT).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"token\":\"\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldUnregisterThePhone() throws Exception {
        mockMvc.perform(delete("/api/v1/push-devices/{token}", TOKEN).with(CLIENT).with(csrf()))
                .andExpect(status().isNoContent());

        verify(pushDeviceCommandService).handle(new UnregisterPushDeviceCommand(HOLDER_ID, TOKEN));
    }

    @Test
    void shouldReturn403ForATrainer() throws Exception {
        mockMvc.perform(post("/api/v1/push-devices").with(TRAINER).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"token\":\"ExponentPushToken[abc123XYZ]\"}"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(pushDeviceCommandService);
    }
}
