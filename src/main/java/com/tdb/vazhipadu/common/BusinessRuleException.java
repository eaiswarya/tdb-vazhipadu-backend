package com.tdb.vazhipadu.common;

/**
 * A well-formed request that conflicts with the current state, e.g. ordering an inactive offering.
 * Mapped to 409 with a machine-readable {@code code}.
 */
public class BusinessRuleException extends RuntimeException {

    private final String code;

    public BusinessRuleException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
