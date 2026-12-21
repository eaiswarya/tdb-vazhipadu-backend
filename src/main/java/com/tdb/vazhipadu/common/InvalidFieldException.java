package com.tdb.vazhipadu.common;

/**
 * A field that passes Bean Validation but breaks a rule that needs context, such as a booking date in the past
 * (which depends on today's date in IST). Mapped to 400 in the same shape as validation errors.
 */
public class InvalidFieldException extends RuntimeException {

    private final String field;

    public InvalidFieldException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String field() {
        return field;
    }
}
