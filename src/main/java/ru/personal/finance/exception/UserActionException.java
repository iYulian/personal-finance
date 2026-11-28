package ru.personal.finance.exception;

import lombok.NoArgsConstructor;

@NoArgsConstructor
public class UserActionException extends RuntimeException {
    public UserActionException(String message) {
        super(message);
    }
}
