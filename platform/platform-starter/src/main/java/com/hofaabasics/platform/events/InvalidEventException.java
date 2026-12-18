package com.hofaabasics.platform.events;

/** Thrown by a consumer when an event can never be processed (missing or malformed fields). Goes to the DLQ without retries. */
public class InvalidEventException extends RuntimeException {
    public InvalidEventException(String message) {
        super(message);
    }
}