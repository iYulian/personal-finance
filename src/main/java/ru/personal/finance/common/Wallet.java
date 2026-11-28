package ru.personal.finance.common;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
public class Wallet {

    private int version;

    private UUID ownerId;

    private List<Category> categories;

    private List<Operation> operations;

    public Wallet(UUID ownerId) {
        this.version = 1;
        this.ownerId = ownerId;
        this.categories = new ArrayList<>();
        this.operations = new ArrayList<>();
    }
}
