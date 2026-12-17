package com.banking.exception;

/** Thrown when an account (or customer) does not exist or is otherwise invalid. */
public class InvalidAccountException extends Exception {

    private static final long serialVersionUID = 1L;

    public InvalidAccountException(String message) {
        super(message);
    }
}
