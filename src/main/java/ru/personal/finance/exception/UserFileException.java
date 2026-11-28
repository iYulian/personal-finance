package ru.personal.finance.exception;

import lombok.NoArgsConstructor;

@NoArgsConstructor
public class UserFileException extends RuntimeException {
    public UserFileException(String message) {
        super(message);
    }
}
