package com.formai.api.recognition.interfaces.rest;

import com.formai.api.recognition.domain.exceptions.MachineNotRecognizableException;
import com.formai.api.recognition.domain.exceptions.RecognitionAttemptNotFoundException;
import com.formai.api.recognition.domain.exceptions.RecognitionServiceUnavailableException;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(
        assignableTypes = {
            RecognitionAttemptsController.class,
            ManualSelectionsController.class,
            RecognizableMachinesController.class,
            MachineUsageReportsController.class,
            MachineAccuracyReportsController.class
        })
/**
 * RecognitionAttemptsControllerAdvice for the recognition context.
 *
 * @author Gonzalo Quedena
 */
public class RecognitionAttemptsControllerAdvice {
    @ExceptionHandler(RecognitionAttemptNotFoundException.class)
    public ProblemDetail handleRecognitionAttemptNotFound(RecognitionAttemptNotFoundException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(MachineNotRecognizableException.class)
    public ProblemDetail handleMachineNotRecognizable(MachineNotRecognizableException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY, ex.getMessage());
    }

    @ExceptionHandler(RecognitionServiceUnavailableException.class)
    public ProblemDetail handleRecognitionServiceUnavailable(
            RecognitionServiceUnavailableException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, ex.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail handleInvalidInput(IllegalArgumentException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
    }
}
