package com.tdb.vazhipadu.common;

/** A resource addressed by the request (path id) does not exist. Mapped to 404. */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
