package com.formai.api.catalog.domain.exceptions;

/**
 * IncompleteUsageGuideException for the catalog context.
 *
 * @author Gonzalo Quedena
 */
public class IncompleteUsageGuideException extends RuntimeException {
    public IncompleteUsageGuideException() {
        super(
                "A complete guide requires an animation of at most 30 seconds, 1 to 4 key steps, 1"
                        + " to 2 common mistakes and at least 8 reference photos");
    }
}
