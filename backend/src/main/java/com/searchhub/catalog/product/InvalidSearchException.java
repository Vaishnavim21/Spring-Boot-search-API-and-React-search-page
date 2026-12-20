package com.searchhub.catalog.product;

/** Thrown for invalid search input; mapped to HTTP 400. */
public class InvalidSearchException extends RuntimeException {

    public InvalidSearchException(String message) {
        super(message);
    }
}
