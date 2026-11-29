package com.formai.api.recognition.domain.exceptions;

/**
 * InsufficientModelAccuracyException for the recognition context.
 *
 * @author Gonzalo Quedena
 */
public class InsufficientModelAccuracyException extends RuntimeException {
    public InsufficientModelAccuracyException() {
        this(java.math.BigDecimal.valueOf(85), java.math.BigDecimal.valueOf(95));
    }

    public InsufficientModelAccuracyException(
            java.math.BigDecimal minTopOne, java.math.BigDecimal minTopThree) {
        super(
                "Activation requires top-1 accuracy of at least "
                        + minTopOne
                        + " and top-3 of at least "
                        + minTopThree
                        + " percent");
    }
}
