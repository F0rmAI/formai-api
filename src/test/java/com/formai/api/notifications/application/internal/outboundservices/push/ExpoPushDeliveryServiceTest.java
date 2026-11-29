package com.formai.api.notifications.application.internal.outboundservices.push;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class ExpoPushDeliveryServiceTest {

    private static final String BASE_URL = "https://exp.test/--/api/v2";
    private static final String TOKEN = "ExponentPushToken[abc123XYZ]";

    @Test
    void shouldSendThePushThroughExpo() {
        var builder = RestClient.builder();
        var server = MockRestServiceServer.bindTo(builder).build();
        var service = new ExpoPushDeliveryService(builder, BASE_URL, "expo-access");
        server.expect(once(), requestTo(BASE_URL + "/push/send"))
                .andExpect(method(POST))
                .andExpect(header("Authorization", "Bearer expo-access"))
                .andExpect(content().contentType(APPLICATION_JSON))
                .andExpect(jsonPath("$[0].to").value(TOKEN))
                .andExpect(jsonPath("$[0].title").value("Hoy toca entrenar"))
                .andExpect(jsonPath("$[0].body").value("Tu sesión Día A te espera."))
                .andRespond(withSuccess("{\"data\":[{\"status\":\"ok\",\"id\":\"ticket-1\"}]}", APPLICATION_JSON));

        assertThat(service.send(TOKEN, "Hoy toca entrenar", "Tu sesión Día A te espera.")).isTrue();
        server.verify();
    }

    @Test
    void shouldReportAFailureWhenExpoRejectsTheToken() {
        var builder = RestClient.builder();
        var server = MockRestServiceServer.bindTo(builder).build();
        var service = new ExpoPushDeliveryService(builder, BASE_URL, "");
        server.expect(once(), requestTo(BASE_URL + "/push/send"))
                .andRespond(withSuccess("{\"data\":[{\"status\":\"error\",\"message\":\"DeviceNotRegistered\"}]}",
                        APPLICATION_JSON));

        assertThat(service.send(TOKEN, "Hoy toca entrenar", "body")).isFalse();
    }

    @Test
    void shouldReportAFailureWhenExpoIsUnavailable() {
        var builder = RestClient.builder();
        var server = MockRestServiceServer.bindTo(builder).build();
        var service = new ExpoPushDeliveryService(builder, BASE_URL, "");
        server.expect(once(), requestTo(BASE_URL + "/push/send")).andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));

        assertThat(service.send(TOKEN, "Hoy toca entrenar", "body")).isFalse();
    }
}
