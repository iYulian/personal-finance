package ru.personal.finance.common;

import lombok.Getter;

@Getter
public enum OperationType {

    INCOME("Доход"), OUTCOME("Расход");

    private final String title;

    OperationType(String title) {
        this.title = title;
    }
}
