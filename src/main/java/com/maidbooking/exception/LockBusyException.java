package com.maidbooking.exception;

public class LockBusyException extends RuntimeException {

    public LockBusyException(String message) {
        super(message);
    }
}
