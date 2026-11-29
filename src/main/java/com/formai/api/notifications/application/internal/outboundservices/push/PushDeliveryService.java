package com.formai.api.notifications.application.internal.outboundservices.push;

public interface PushDeliveryService {

    boolean send(String token, String title, String body);
}
