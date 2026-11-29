package com.formai.api.notifications.interfaces.rest;

import com.formai.api.notifications.domain.exceptions.InvalidPushTokenException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(assignableTypes = PushDevicesController.class)
public class PushDevicesControllerAdvice {

    @ExceptionHandler(InvalidPushTokenException.class)
    public ProblemDetail handleInvalidPushToken(InvalidPushTokenException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY, ex.getMessage());
    }
}
