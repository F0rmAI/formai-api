package com.formai.api.notifications.domain.exceptions;

public class InvalidPushTokenException extends RuntimeException {

    public InvalidPushTokenException() {
        super("The push token must be an Expo push token, such as ExponentPushToken[...]");
    }
}
