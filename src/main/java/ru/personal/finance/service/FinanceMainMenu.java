package ru.personal.finance.service;

import ru.personal.finance.proxy.UserProxy;
import ru.personal.finance.util.FinanceScannerUtil;

import java.util.Scanner;

public class FinanceMainMenu {

    public static final String HELP = """
            ГЛАВНОЕ МЕНЮ
            
            2 — Открыть кошелёк. Здесь можно записать доход или расход, изменить
                бюджет, посмотреть историю и сформировать отчёт.
            1 — Сменить пользователя. Откроется меню входа и регистрации.
            0 — Завершить работу приложения.
            
            Если вы вошли впервые, выберите 2, а затем в кошельке выберите 1,
            чтобы создать категории. Если категории уже есть, можно сразу добавлять
            операции. Все внесённые изменения сохраняются автоматически.
            """;

    public static final String HAVE_NOT_ACTIVE_USER = "Нет выбран активный пользователь. Выход из системы";

    public static void main(String[] args) {
        try (Scanner scanner = new Scanner(System.in)) {
            UserProxy user = null;
            while (true) {
                if (user == null) {
                    user = FinanceUserService.userMenu(user, scanner);
                }
                if (user == null) {
                    System.out.println(HAVE_NOT_ACTIVE_USER);
                    break;
                }
                System.out.println("""
                        Для пользователя %s доступны действия:
                        0 - Закончить работу.
                        1 - Сменить пользователя.
                        2 - Работа с кошельком.
                        3 - Help.
                        """.formatted(user.getUserLogin()));
                int action = FinanceScannerUtil.scanLimitedInt(scanner, 0, 3);
                if (action == 0) {
                    break;
                }
                if (action == 1) {
                    user = FinanceUserService.userMenu(user, scanner);
                    continue;
                }
                if (action == 2) {
                    FinanceWalletService.walletMenu(user, scanner);
                    continue;
                }
                if (action == 3) {
                    System.out.println(HELP);
                }
            }
        }
    }
}
