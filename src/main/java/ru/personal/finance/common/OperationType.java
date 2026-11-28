package ru.personal.finance.common;

public enum OperationType {
    INCOME("Доход"), OUTCOME("Расход");

    private final String title;

    OperationType(String title) {
        this.title = title;
    }

    public String getTitle() {
        return title;
    }
}
