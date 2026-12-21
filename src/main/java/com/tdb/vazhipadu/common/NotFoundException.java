package com.tdb.vazhipadu.common;

/** A referenced resource (temple, offering, order) does not exist. Mapped to 404. */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
