package com.infosys.vms.exception;

public class DeadlineExpiredException extends RuntimeException {
    public DeadlineExpiredException(String message) {
        super(message);
    }
}
