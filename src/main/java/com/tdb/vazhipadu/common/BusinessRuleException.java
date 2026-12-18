package com.tdb.vazhipadu.common;

/** Request conflicts with the current state (e.g. inactive offering). Mapped to 409 with a machine-readable code. */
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
