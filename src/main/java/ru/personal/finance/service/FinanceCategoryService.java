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

    public static final String CATEGORY_STRING_FORMAT = "%s - %s (%s)";

    public static final String WRITE_LIMIT = "Введите лимит для категории";

    public static final String CATEGORY_LIST_MESSAGE = "Список категорий %s";

    public static final String WRIET_CATEGORY_NAME = "Введите название категории";

    public static final String CATEGORY_LIMIT_DELETED = "Для категории %s снят лимит";

    public static final String WRIET_CATEGORY_NUM = "Введите номер категории из списка";

    public static final String WRITE_NEW_CATEGORY_NAME = "Введите новое название категории";

    public static final String CATEGORY_LIMIT_UPDATED = "Для категории %s установлен лимит %s₽";

    public static final String CATEGORY_CREATE_WITH_TYPE = "Создана категория типа %s с наименованием %s";

    public static final String CATEGORY_RENAMED = "Переименована категория типа %s, новое наименование %s";

    public static final String DELETE_CATEGORY_LIMIT_ERROR = "Ошибка при попытке снять лимит. Ошибка - %s";

    public static final String RENAME_CATEGORY_ERROR = "Ошибка при попытке переименовать категорию. Ошибка - %s";

    public static final String VIEW_CATEGORY_ERROR = "Ошибка при попытке посмотреть список категорий. Ошибка - %s";

    public static final String DELETE_CATEGORY_ERROR = "Ошибка при попытке установить или изменить лимит. Ошибка - %s";

    public static final String CREATE_INCOME_CATEGORY_ERROR = "Ошибка при попытке создать категорию доходов. Ошибка - %s";

    public static final String CATEGORY_NOT_FOUND_CREATE_NEW = "Категорий %s пока нет. Создайте категории в меню категорий";

    public static final String CREATE_OUTCOME_CATEGORY_ERROR = "Ошибка при попытке создать категорию расходов. Ошибка - %s";

    public static final String ONLY_OUTCOME_CATEGORY = "Лимиты доступны только для расходных категории. Возврат в меню категорий";

    public static final String CATEGORY_ALREADY_EXISTS = "Категория типа %s с наименованием %s уже существует. Возврат в меню категорий";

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
                    System.out.println(VIEW_CATEGORY_ERROR.formatted(e.getMessage()));
                }
                continue;
            }
            if (action == 2) {
                try {
                    addCategory(OperationType.INCOME, user, scanner);
                } catch (Exception e) {
                    System.out.println(CREATE_INCOME_CATEGORY_ERROR.formatted(e.getMessage()));
                }
                continue;
            }
            if (action == 3) {
                try {
                    addCategory(OperationType.OUTCOME, user, scanner);
                } catch (Exception e) {
                    System.out.println(CREATE_OUTCOME_CATEGORY_ERROR.formatted(e.getMessage()));
                }
                continue;
            }
            if (action == 4) {
                try {
                    renameCategory(user, scanner);
                } catch (Exception e) {
                    System.out.println(RENAME_CATEGORY_ERROR.formatted(e.getMessage()));
                }
                continue;
            }
            if (action == 5) {
                try {
                    addCategoryLimit(user, scanner);
                } catch (Exception e) {
                    System.out.println(DELETE_CATEGORY_ERROR.formatted(e.getMessage()));
                }
                continue;
            }
            if (action == 6) {
                try {
                    revokeCategoryLimit(user, scanner);
                } catch (Exception e) {
                    System.out.println(DELETE_CATEGORY_LIMIT_ERROR.formatted(e.getMessage()));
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
                System.out.println(CATEGORY_LIST_MESSAGE.formatted(type == null ? "" : type.getTitle()));
            }
            System.out.println(CATEGORY_STRING_FORMAT.formatted(counter, category.getName(), category.getType().getTitle()));
            counter++;
        }
        if (counter == 0) {
            System.out.println(CATEGORY_NOT_FOUND_CREATE_NEW.formatted(type == null ? "" : type.getTitle()));
        }
    }

    public static Optional<Category> getCategory(UserProxy user, Scanner scanner, OperationType type) {
        List<Category> categories = user.getWalletCategoriesByType(type);
        if (categories.isEmpty()) {
            return Optional.empty();
        }
        showCategoriesByType(user, type);
        System.out.println(WRIET_CATEGORY_NUM);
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
        System.out.println(WRIET_CATEGORY_NAME);
        String name = FinanceScannerUtil.scanNoEmptyString(scanner);
        if (isCategoryPresent(name, type, user)) {
            System.out.println(CATEGORY_ALREADY_EXISTS.formatted(type.getTitle(), name));
            return;
        }
        user.addWalletCategory(type, name);
        System.out.println(CATEGORY_CREATE_WITH_TYPE.formatted(type.getTitle(), name));
    }

    private static void renameCategory(UserProxy user, Scanner scanner) {
        Optional<Category> optionalCategory = getCategory(user, scanner, null);
        if (optionalCategory.isEmpty()) {
            System.out.println(CATEGORY_NOT_FOUND_CREATE_NEW.formatted(""));
            return;
        }
        Category category = optionalCategory.get();
        System.out.println(WRITE_NEW_CATEGORY_NAME);
        String name = FinanceScannerUtil.scanNoEmptyString(scanner);
        if (isCategoryPresent(name, category.getType(), user)) {
            System.out.println(CATEGORY_ALREADY_EXISTS.formatted(category.getType().getTitle(), name));
            return;
        }
        user.updateWalletCategoryName(category, name);
        System.out.println(CATEGORY_RENAMED.formatted(category.getType().getTitle(), name));
    }

    private static void addCategoryLimit(UserProxy user, Scanner scanner) {
        Optional<Category> optionalCategory = getCategory(user, scanner, OperationType.OUTCOME);
        if (optionalCategory.isEmpty()) {
            System.out.println(CATEGORY_NOT_FOUND_CREATE_NEW.formatted(""));
            return;
        }
        Category category = optionalCategory.get();
        if (category.getType() != OperationType.OUTCOME) {
            System.out.println(ONLY_OUTCOME_CATEGORY);
            return;
        }
        System.out.println(WRITE_LIMIT);
        BigDecimal limitAmount = FinanceScannerUtil.scanBigDecimalAmount(scanner);
        user.updateWalletLimit(category, limitAmount);
        System.out.println(CATEGORY_LIMIT_UPDATED.formatted(category.getName(), limitAmount));
    }

    private static void revokeCategoryLimit(UserProxy user, Scanner scanner) {
        Optional<Category> optionalCategory = getCategory(user, scanner, OperationType.OUTCOME);
        if (optionalCategory.isEmpty()) {
            System.out.println(CATEGORY_NOT_FOUND_CREATE_NEW.formatted(""));
            return;
        }
        Category category = optionalCategory.get();
        if (category.getType() != OperationType.OUTCOME) {
            System.out.println(ONLY_OUTCOME_CATEGORY);
            return;
        }
        user.updateWalletLimit(category, null);
        System.out.println(CATEGORY_LIMIT_DELETED.formatted(category.getName()));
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
