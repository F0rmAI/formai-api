package com.formai.api.catalog.interfaces.rest;

import com.formai.api.catalog.domain.exceptions.IncompleteUsageGuideException;
import com.formai.api.catalog.domain.exceptions.InvalidMachineStateException;
import com.formai.api.catalog.domain.exceptions.MachineAlreadyExistsException;
import com.formai.api.catalog.domain.exceptions.MachineNotFoundException;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * MachinesControllerAdvice for the catalog context.
 *
 * @author Gonzalo Quedena
 */
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(assignableTypes = MachinesController.class)
public class MachinesControllerAdvice {
    @ExceptionHandler(
            com.formai.api.catalog.domain.exceptions.GuideDraftGenerationUnavailableException.class)
    public ProblemDetail handleDraftUnavailable(
            com.formai.api.catalog.domain.exceptions.GuideDraftGenerationUnavailableException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, ex.getMessage());
    }

    @ExceptionHandler(MachineAlreadyExistsException.class)
    public ProblemDetail handleMachineAlreadyExists(MachineAlreadyExistsException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(MachineNotFoundException.class)
    public ProblemDetail handleMachineNotFound(MachineNotFoundException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(IncompleteUsageGuideException.class)
    public ProblemDetail handleIncompleteUsageGuide(IncompleteUsageGuideException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY, ex.getMessage());
    }

    @ExceptionHandler(InvalidMachineStateException.class)
    public ProblemDetail handleInvalidMachineState(InvalidMachineStateException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail handleInvalidInput(IllegalArgumentException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleConcurrentDuplicate(DataIntegrityViolationException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Machine name already exists");
    }
}
