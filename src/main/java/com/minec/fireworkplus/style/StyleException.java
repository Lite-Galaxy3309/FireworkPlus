package com.minec.fireworkplus.style;

/**
 * Thrown when a style or composite style name cannot be resolved.
 */
public class StyleException extends Exception {

    private static final long serialVersionUID = 1L;

    public StyleException(String message) {
        super(message);
    }
}
