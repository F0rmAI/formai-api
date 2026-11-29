package com.formai.api.notifications.application.internal.outboundservices.push;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.util.List;

import static org.springframework.http.MediaType.APPLICATION_JSON;

// Sends through Expo's push service (https://docs.expo.dev/push-notifications/sending-notifications/),
// which forwards to APNs and FCM; it works for Expo Go and for native builds. EXPO_ACCESS_TOKEN is only
// needed when the Expo project enforces push security. Never log the token: it addresses one phone.
// A failure is reported as false so the dispatcher retries it.
@Service
public class ExpoPushDeliveryService implements PushDeliveryService {

    private static final Logger log = LoggerFactory.getLogger(ExpoPushDeliveryService.class);

    private final RestClient restClient;
    private final String accessToken;

    public ExpoPushDeliveryService(RestClient.Builder restClientBuilder,
                                   @Value("${notifications.push.expo.base-url:https://exp.host/--/api/v2}") String baseUrl,
                                   @Value("${notifications.push.expo.access-token:}") String accessToken) {
        this.restClient = restClientBuilder.baseUrl(baseUrl).build();
        this.accessToken = accessToken;
    }

    @Override
    public boolean send(String token, String title, String body) {
        try {
            var request = restClient.post()
                    .uri("/push/send")
                    .contentType(APPLICATION_JSON)
                    .accept(APPLICATION_JSON);
            if (accessToken != null && !accessToken.isBlank()) {
                request = request.header("Authorization", "Bearer " + accessToken);
            }
            var response = request
                    // A list of messages makes Expo answer with a list of tickets, one per message.
                    .body(List.of(new PushMessage(token, title, body, "default")))
                    .retrieve()
                    .body(PushResponse.class);
            var ticket = response == null || response.data() == null || response.data().isEmpty()
                    ? null : response.data().getFirst();
            if (ticket != null && "ok".equals(ticket.status())) {
                log.info("Push \"{}\" accepted by Expo", title);
                return true;
            }
            log.warn("Push \"{}\" rejected by Expo ({})", title, ticket == null ? "no ticket" : ticket.message());
            return false;
        } catch (RestClientResponseException ex) {
            log.warn("Push \"{}\" could not be sent (HTTP {})", title, ex.getStatusCode().value());
            return false;
        } catch (RestClientException ex) {
            log.warn("Push \"{}\" could not be sent ({})", title, ex.getClass().getSimpleName());
            return false;
        }
    }

    private record PushMessage(String to, String title, String body, String sound) {}

    private record PushTicket(String status, String message) {}

    private record PushResponse(List<PushTicket> data) {}
}
