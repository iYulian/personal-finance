package ru.personal.finance.service;

import ru.personal.finance.common.Category;
import ru.personal.finance.common.Operation;
import ru.personal.finance.common.OperationType;
import ru.personal.finance.proxy.UserProxy;
import ru.personal.finance.util.FinanceScannerUtil;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

import static ru.personal.finance.util.FinanceScannerUtil.scanBigDecimalAmount;
import static ru.personal.finance.util.FinanceScannerUtil.scanLocalDate;

public class FinanceWalletService {

    public static final String HELP = """
            КОШЕЛЁК
            
            1 — Работа с категориями и бюджетами.
            2 — Добавить доход, например зарплату или бонус.
            3 — Добавить расход, например покупку продуктов или поездку на такси.
            4 — Посмотреть историю операций с датами, категориями и суммами.
            5 — Открыть отчёты, экспорт и импорт.
            0 — Вернуться в главное меню.
            
            Чтобы записать операцию, выберите её тип, затем введите номер категории
            из показанного списка. При выборе категории номер 0 означает первую
            категорию. Если список пуст, сначала создайте категорию через пункт 1.
            
            Сумму вводите без пробелов, например 300, 1250,50 или 1250.50.
            Допускается положительная сумма с точностью до копеек. Дату вводите
            в формате ГГГГ-ММ-ДД. Для сегодняшней даты достаточно нажать Enter.
            
            Если расход превысит бюджет категории или общие расходы превысят доходы,
            программа сохранит операцию и покажет предупреждение.
            """;

    public static final String CATEGORY_FORMAT = "%s  %-7s  %-24s  %12s ₽%n";

    public static final String OPERATION_ADDED = "Операция добавлена";

    public static final String NO_OPERATION_IN_WALLET = "В кошельке пока нет операций";

    public static final String ADD_INCOME_IN_WALLET_ERROR = "Ошибка при попытке добавить доход в кошелек. Ошибка - %s";

    public static final String ADD_OUTCOME_IN_WALLET_ERROR = "Ошибка при попытке добавить расход в кошелек. Ошибка - %s";

    public static final String NO_CATEGORY_TYPE_OPPERATIONS = "Нет категорий типа %s для добавления операции. Создайте категории в меню категорий";

    public static final String WALLET_OPERATION_HISTORY_FORMATION_EXCEPTION = "Ошибка при попытке формирования истории операций кошелека. Ошибка - %s";

    public static void walletMenu(UserProxy user, Scanner scanner) {
        while (true) {
            System.out.println("""
                    Кошелёк пользователя %s
                    0 - Вернуться в главное меню.
                    1 - Работа с категориями.
                    2 - Добавить доход.
                    3 - Добавить расход.
                    4 - История операций.
                    5 - Отчёты и файлы.
                    6 - Help.
                    """.formatted(user.getUserLogin()));
            int action = FinanceScannerUtil.scanLimitedInt(scanner, 0, 6);
            if (action == 0) {
                break;
            }
            if (action == 1) {
                FinanceCategoryService.walletMenu(user, scanner);
                continue;
            }
            if (action == 2) {
                try {
                    addOperation(OperationType.INCOME, user, scanner);
                } catch (Exception e) {
                    System.out.println(ADD_INCOME_IN_WALLET_ERROR.formatted(e.getMessage()));
                }
                continue;
            }
            if (action == 3) {
                try {
                    addOperation(OperationType.OUTCOME, user, scanner);
                } catch (Exception e) {
                    System.out.println(ADD_OUTCOME_IN_WALLET_ERROR.formatted(e.getMessage()));
                }
                continue;
            }
            if (action == 4) {
                try {
                    showWalletOperations(user);
                } catch (Exception e) {
                    System.out.println(WALLET_OPERATION_HISTORY_FORMATION_EXCEPTION.formatted(e.getMessage()));
                }
                continue;
            }
            if (action == 5) {
                FinanceReportService.reportMenu(user, scanner);
            }
            if (action == 6) {
                System.out.println(HELP);
            }
        }
    }

    private static void addOperation(OperationType type, UserProxy user, Scanner scanner) {
        Optional<Category> optionalCategory = FinanceCategoryService.getCategory(user, scanner, type);
        if (optionalCategory.isEmpty()) {
            System.out.println(NO_CATEGORY_TYPE_OPPERATIONS.formatted(type.getTitle()));
            return;
        }
        Category category = optionalCategory.get();
        BigDecimal amount = scanBigDecimalAmount(scanner);
        LocalDate date = scanLocalDate(scanner);
        user.addWalletOperation(category, amount, date);
        System.out.println(OPERATION_ADDED);
    }

    public static void showWalletOperations(UserProxy user) {
        if (user.getWalletOperations().isEmpty()) {
            System.out.println(NO_OPERATION_IN_WALLET);
            return;
        }
        Map<UUID, Category> categories = new HashMap<>();
        for (Category category : user.getWalletCategories()) {
            categories.put(category.getId(), category);
        }
        for (Operation operation : user.getWalletOperations()) {
            Category category = categories.get(operation.getCategoryId());
            System.out.printf(CATEGORY_FORMAT, operation.getDate(), category.getType().getTitle(),
                    category.getName(), bigDecimalToString(operation.getAmount()));
        }
    }

    public static Map<UUID, BigDecimal> getTotalsForCategoriesId(UserProxy user, LocalDate from, LocalDate to) {
        Map<UUID, BigDecimal> totals = new HashMap<>();
        for (Operation operation : user.getWalletOperations()) {
            LocalDate date = operation.getDate();
            if ((from == null || !date.isBefore(from)) && (to == null || !date.isAfter(to))) {
                totals.merge(operation.getCategoryId(), operation.getAmount(), BigDecimal::add);
            }
        }
        return totals;
    }

    public static BigDecimal getBalanceForOperations(UserProxy user, Map<UUID, BigDecimal> totals) {
        BigDecimal balance = BigDecimal.ZERO;
        for (Category category : user.getWalletCategories()) {
            BigDecimal sum = totals.getOrDefault(category.getId(), BigDecimal.ZERO);
            balance = category.getType() == OperationType.INCOME ? balance.add(sum) : balance.subtract(sum);
        }
        return balance;
    }

    public static String bigDecimalToString(BigDecimal amount) {
        return amount.setScale(2).toPlainString().replace('.', ',');
    }
}
