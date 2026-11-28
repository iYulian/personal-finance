package ru.personal.finance.common;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
public class User {

    private UUID id;

    private String login;

    private byte[] password;

    private Wallet wallet;

    public User(String login, byte[] password) {
        this.id = UUID.randomUUID();
        this.login = login;
        this.password = password;
        this.wallet = new Wallet(id);
    }
}
