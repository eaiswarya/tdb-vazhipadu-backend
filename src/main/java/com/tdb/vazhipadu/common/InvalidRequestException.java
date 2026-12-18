package com.tdb.vazhipadu.common;

/** Request is well-formed JSON but breaks an input rule that Bean Validation can't express. Mapped to 400. */
public class InvalidRequestException extends RuntimeException {

    public InvalidRequestException(String message) {
        super(message);
    }
}
