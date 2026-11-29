package com.formai.api.recognition.interfaces.rest;

import com.formai.api.recognition.domain.exceptions.InsufficientModelAccuracyException;
import com.formai.api.recognition.domain.exceptions.InvalidConfidenceThresholdException;
import com.formai.api.recognition.domain.exceptions.ModelVersionNotFoundException;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * RecognitionModelsControllerAdvice for the recognition context.
 *
 * @author Gonzalo Quedena
 */
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(assignableTypes = RecognitionModelsController.class)
public class RecognitionModelsControllerAdvice {
    @ExceptionHandler(InsufficientModelAccuracyException.class)
    public ProblemDetail handleInsufficientModelAccuracy(InsufficientModelAccuracyException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY, ex.getMessage());
    }

    @ExceptionHandler(InvalidConfidenceThresholdException.class)
    public ProblemDetail handleInvalidConfidenceThreshold(InvalidConfidenceThresholdException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY, ex.getMessage());
    }

    @ExceptionHandler(ModelVersionNotFoundException.class)
    public ProblemDetail handleModelVersionNotFound(ModelVersionNotFoundException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail handleInvalidInput(IllegalArgumentException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
    }
}
