package com.minec.fireworkplus.command;

/**
 * A user-facing command syntax error.
 */
public class ParseException extends Exception {

    private static final long serialVersionUID = 1L;

    public ParseException(String message) {
        super(message);
    }
}
