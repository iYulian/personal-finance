package ru.personal.finance.service;

import ru.personal.finance.common.Category;
import ru.personal.finance.common.OperationType;
import ru.personal.finance.proxy.UserProxy;
import ru.personal.finance.util.FinanceScannerUtil;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Scanner;

public class FinanceCategoryService {
    public static final String HELP = """
            КАТЕГОРИИ
            
            1 — Показать категории кошелька.
            2 — Создать категорию доходов, например «Зарплата».
            3 — Создать категорию расходов, например «Еда».
            4 — Переименовать категорию. Все её прежние операции сохранятся.
            5 — Установить или изменить лимит расходов по категории.
            6 — Снять лимит. Категория и история расходов сохранятся.
            0 — Вернуться в кошелёк.
            
            Бюджет действует за всё время учёта. Если установить или изменить лимит
            после нескольких покупок, эти покупки тоже войдут в расчёт.
            
            Например, при лимите 4000 ₽ покупки на 300 ₽ и 500 ₽ оставят 3200 ₽.
            При расходовании 80% бюджета появится статус «Приближается лимит».
            При точном достижении лимита статус станет «Исчерпан», а при превышении —
            «Превышен». Отрицательный остаток показывает сумму перерасхода.
            """;

    public static void walletMenu(UserProxy user, Scanner scanner) {
        while (true) {
            System.out.println("""
                    Меню категорий:
                    0 - В меню кошелька.
                    1 - Список категорий.
                    2 - Создать категорию доходов.
                    3 - Создать категорию расходов.
                    4 - Переименовать категорию.
                    5 - Установить или изменить лимит.
                    6 - Снять лимит.
                    7 - Help.
                    """.formatted(user.getUserLogin()));
            int action = FinanceScannerUtil.scanLimitedInt(scanner, 0, 7);
            if (action == 0) {
                break;
            }
            if (action == 1) {
                try {
                    showCategoriesByType(user, null);
                } catch (Exception e) {
                    System.out.println("Ошибка при попытке посмотреть список категорий. Ошибка - %s".formatted(e.getMessage()));
                }
                continue;
            }
            if (action == 2) {
                try {
                    addCategory(OperationType.INCOME, user, scanner);
                } catch (Exception e) {
                    System.out.println("Ошибка при попытке создать категорию доходов. Ошибка - %s".formatted(e.getMessage()));
                }
                continue;
            }
            if (action == 3) {
                try {
                    addCategory(OperationType.OUTCOME, user, scanner);
                } catch (Exception e) {
                    System.out.println("Ошибка при попытке создать категорию расходов. Ошибка - %s".formatted(e.getMessage()));
                }
                continue;
            }
            if (action == 4) {
                try {
                    renameCategory(user, scanner);
                } catch (Exception e) {
                    System.out.println("Ошибка при попытке переименовать категорию. Ошибка - %s".formatted(e.getMessage()));
                }
                continue;
            }
            if (action == 5) {
                try {
                    addCategoryLimit(user, scanner);
                } catch (Exception e) {
                    System.out.println("Ошибка при попытке установить или изменить лимит. Ошибка - %s".formatted(e.getMessage()));
                }
                continue;
            }
            if (action == 6) {
                try {
                    revokeCategoryLimit(user, scanner);
                } catch (Exception e) {
                    System.out.println("Ошибка при попытке снять лими. Ошибка - %s".formatted(e.getMessage()));
                }
            }
            if (action == 7) {
                System.out.println(HELP);
            }
        }
    }

    public static void showCategoriesByType(UserProxy user, OperationType type) {
        List<Category> categories = user.getWalletCategoriesByType(type);
        int counter = 0;
        for (Category category : categories) {
            if (counter == 0) {
                System.out.println("Список категорий %s".formatted(type == null ? "" : type.getTitle()));
            }
            System.out.println("%s - %s (%s)".formatted(counter, category.getName(), category.getType().getTitle()));
            counter++;
        }
        if (counter == 0) {
            System.out.println("Категорий %s пока нет. Создайте категории в меню категорий"
                    .formatted(type == null ? "" : type.getTitle()));
        }
    }

    public static Optional<Category> getCategory(UserProxy user, Scanner scanner, OperationType type) {
        List<Category> categories = user.getWalletCategoriesByType(type);
        if (categories.isEmpty()) {
            return Optional.empty();
        }
        showCategoriesByType(user, type);
        System.out.println("Введите номер категории из списка");
        List<Integer> ints = new ArrayList<>();
        for (int i = 0; i < categories.size(); i++) {
            if (type == null || categories.get(i).getType().equals(type)) {
                ints.add(i);
            }
        }
        int categoryNum = FinanceScannerUtil.scanLimitedInt(scanner, ints);
        return Optional.of(categories.get(categoryNum));
    }

    private static void addCategory(OperationType type, UserProxy user, Scanner scanner) {
        System.out.println("Введите название категории");
        String name = FinanceScannerUtil.scanNoEmptyString(scanner);
        if (isCategoryPresent(name, type, user)) {
            System.out.println("Категория типа %s с наименованием %s уже существует. Возврат в меню категорий".formatted(type.getTitle(), name));
            return;
        }
        user.addWalletCategory(type, name);
        System.out.println("Создана категория типа %s с наименованием %s".formatted(type.getTitle(), name));
    }

    private static void renameCategory(UserProxy user, Scanner scanner) {
        Optional<Category> optionalCategory = getCategory(user, scanner, null);
        if (optionalCategory.isEmpty()) {
            System.out.println("Категорий %s пока нет. Создайте категории в меню категорий".formatted(""));
            return;
        }
        Category category = optionalCategory.get();
        System.out.println("Введите новое название категории");
        String name = FinanceScannerUtil.scanNoEmptyString(scanner);
        if (isCategoryPresent(name, category.getType(), user)) {
            System.out.println("Категория типа %s с наименованием %s уже существует. Возврат в меню категорий".formatted(category.getType().getTitle(), name));
            return;
        }
        user.updateWalletCategoryName(category, name);
        System.out.println("Переименована категория типа %s, новое наименование %s".formatted(category.getType().getTitle(), name));
    }

    private static void addCategoryLimit(UserProxy user, Scanner scanner) {
        Optional<Category> optionalCategory = getCategory(user, scanner, OperationType.OUTCOME);
        if (optionalCategory.isEmpty()) {
            System.out.println("Категорий %s пока нет. Создайте категории в меню категорий".formatted(""));
            return;
        }
        Category category = optionalCategory.get();
        if (category.getType() != OperationType.OUTCOME) {
            System.out.println("Лимиты доступны только для расходных категории. Возврат в меню категорий");
            return;
        }
        System.out.println("Введите лимит для категории");
        BigDecimal limitAmount = FinanceScannerUtil.scanBigDecimalAmount(scanner);
        user.updateWalletLimit(category, limitAmount);
        System.out.println("Для категории %s установлен лимит %s₽".formatted(category.getName(), limitAmount));
    }

    private static void revokeCategoryLimit(UserProxy user, Scanner scanner) {
        Optional<Category> optionalCategory = getCategory(user, scanner, OperationType.OUTCOME);
        if (optionalCategory.isEmpty()) {
            System.out.println("Категорий %s пока нет. Создайте категории в меню категорий".formatted(""));
            return;
        }
        Category category = optionalCategory.get();
        if (category.getType() != OperationType.OUTCOME) {
            System.out.println("Лимиты доступны только для расходных категории. Возврат в меню категорий");
            return;
        }
        user.updateWalletLimit(category, null);
        System.out.println("Для категории %s снят лимит".formatted(category.getName()));
    }

    private static boolean isCategoryPresent(String name, OperationType type, UserProxy user) {
        for (Category category : user.getWalletCategoriesByType(type)) {
            if (category.getName().equalsIgnoreCase(name)) {
                return true;
            }
        }
        return false;
    }
}
