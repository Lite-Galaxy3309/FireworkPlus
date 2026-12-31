package com.minec.fireworkplus.sim;

/**
 * Thrown when a new show would exceed the configured active firework limit.
 */
public class CapacityException extends Exception {

    private static final long serialVersionUID = 1L;

    public CapacityException(String message) {
        super(message);
    }
}
