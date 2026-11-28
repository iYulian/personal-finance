package ru.personal.finance.common;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
public class Operation {
    private UUID id;
    private UUID categoryId;
    private BigDecimal amount;
    private LocalDate date;

    public Operation(UUID categoryId, BigDecimal amount, LocalDate date) {
        this.id = UUID.randomUUID();
        this.categoryId = categoryId;
        this.amount = amount;
        this.date = date;
    }
}
