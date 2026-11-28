package ru.personal.finance.common;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
public class Category {
    private UUID id;
    private OperationType type;
    private String name;
    private BigDecimal limit;

    public Category(OperationType type, String name) {
        this.id = UUID.randomUUID();
        this.type = type;
        this.name = name;
    }
}
