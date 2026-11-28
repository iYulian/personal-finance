package ru.personal.finance.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import ru.personal.finance.common.Category;
import ru.personal.finance.common.Operation;
import ru.personal.finance.common.OperationType;
import ru.personal.finance.common.Wallet;
import ru.personal.finance.proxy.UserProxy;
import ru.personal.finance.util.FinanceFileUtil;
import ru.personal.finance.util.FinanceScannerUtil;

import java.io.IOException;
import java.io.Reader;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.*;

import static ru.personal.finance.service.FinanceWalletService.bigDecimalToString;

public class FinanceReportService {
    public static final String HELP = """
            ОТЧЁТЫ И ФАЙЛЫ
            
            1 — Полный отчёт за всё время. Показывает доходы и расходы по категориям,
                общие суммы, баланс кошелька и остатки бюджетов.
            2 — Отчёт по выбранным категориям и периоду.
            3 — Экспорт кошелька в JSON. Укажите имя нового файла, например wallet.json.
            4 — Импорт кошелька из JSON. Выберите снимок своего кошелька. Введите «да»,
                чтобы заменить текущие категории, бюджеты и операции содержимым снимка.
                Любой другой ответ отменяет импорт.
            0 — Вернуться в кошелёк.
            
            Как сформировать выборку
            На экране выбора категорий нажмите 1, затем введите номер категории.
            Повторите для остальных категорий. Чтобы закончить выбор, нажмите 0.
            Если сразу нажать 0, в расчёт войдут все категории.
            
            Затем введите даты начала и окончания периода. Обе границы включаются.
            Enter в любом из этих полей подставляет сегодняшнюю дату. Например, для
            отчёта за весь ноябрь введите 2026-11-01 и 2026-11-30. Суммы доходов
            и расходов будут рассчитаны по выборке, а баланс и таблица бюджетов
            покажут состояние всего кошелька за всё время.
            
            Куда вывести результат
            1 — Показать отчёт в терминале.
            2 — Записать отчёт в текстовый файл, например report-november.txt.
                Если файл с таким именем уже существует, его содержимое будет заменено.
            0 — Вернуться в меню отчётов.
            
            Если указать только имя файла, он будет создан в рабочем каталоге,
            из которого запущена программа.
            """;

    public static final String REPORT_CATEGORY_FORMAT = "  %-24s %12s ₽%s%n";

    public static final String REPORT_ROW_FORMAT = "%-24s %12s %12s %12s  %s%n";

    public static final String YES = "да";

    public static final String RUB = " ₽\n";

    public static final String LIMIT = "Лимит";

    public static final String UNDERLINING = "—";

    public static final String USED = "Исчерпан";

    public static final String SPEND = "Потрачено";

    public static final String REMAINS = "Остаток";

    public static final String NO_ONE = "Ни одной";

    public static final String EXCEEDED = "Превышен";

    public static final String CATEGORY = "Категория";

    public static final String CONDITION = "Состояние";

    public static final String UNLIMITED = "Не ограничен";

    public static final String AVAILABLE = "Есть остаток";

    public static final String FILE_IS_EMPTY = "Файл пуст";

    public static final String PERCENT_FOR_WARNING = "0.80";

    public static final String WARNING = "Приближается лимит";

    public static final String REPORT_SAVED = "Отчёт сохранён";

    public static final String ALL_TIME_INCOME = "Общий доход: ";

    public static final String OF_CATEGORY = "%s по категориям\n";

    public static final String IMPORT_CANCELED = "Импорт отменён";

    public static final String FILE_LIMIT = "Лимит дохода в файле";

    public static final String ALL_TIME_OUTCOME = "Общие расходы: ";

    public static final String INCORRECT_LIMIT = "Некорректный лимит";

    public static final String WALLET_IMPORTED = "Кошелёк импортирован";

    public static final String PERIOD_START_DATE = "Дата начала периода";

    public static final String ALL_TIME_BALANCE = "Баланс за всё время: ";

    public static final String PERIOD_END_DATE = "Дата окончания периода";

    public static final String ALL_TIME_BUDGET = "Бюджеты за всё время, ₽\n";

    public static final String WRITE_PATH_TO_JSON = "Введите путь к JSON-файлу";

    public static final String INCORRECT_AMOUNT = "Некорректная сумма операции";

    public static final String JSON_IS_NOT_CORRECT = "Некорректный JSON в файле";

    public static final String WRITE_NEW_FILE_PATH = "Введите путь к новому файлу:";

    public static final String HAVE_NOT_OPERATION = "  За выбранный период операций нет";

    public static final String OPEARATION_WITHOUT_DATE = "В файле есть операция без даты";

    public static final String REPORT_FOR_PERIOD = "Отчёт по выборке за период с %s по %s\n";

    public static final String INCORRECT_OPERATION_IN_FILE = "Некорректная операция в файле";

    public static final String FILE_SAVED = "Json сохранён по пути относительно корня проекта %s";

    public static final String DATA_NOT_FOUND = "За выбранный период нет данных для формирования отчета";

    public static final String JSON_FORMAT_EXCEPTION = "Файл содержит чужой кошелёк или неверный формат";

    public static final String INCORRECT_FILE_CATEGORY = "Некорректная или повторяющаяся категория в файле";

    public static final String JSON_IMPORT_ERROR = "Ошибка при попытке импортировать json файл. Ошибка - %s";

    public static final String JSON_EXPORT_ERROR = "Ошибка при попытке экспортировать json файл. Ошибка - %s";

    public static final String CATEGORY_NOT_FOUND = "Категорий %s пока нет. Создайте категории в меню категорий";

    public static final String REPLACE_WALLET = "Заменить текущий кошелёк данными из файла? Введите «да» для подтверждения";

    public static final String DATE_START_IS_AFTER_END = "Дата начала позже даты окончания. Возврат в меню отчетов и файлов";

    public static final String FILE_PATH_TO_USERS_PACKAGE = "Выбран путь до каталога с учётными записями. Возврат в меню отчетов и файлов";

    public static final String FILE_ALREADY_EXISTS = "Выбран путь до существующего файла. Выбирайте путь по которому нет файлов. Возврат в меню отчетов и файлов";

    public static void reportMenu(UserProxy user, Scanner scanner) {
        while (true) {
            System.out.println("""
                    Отчёты и файлы
                    0 - Назад.
                    1 - Полный отчёт.
                    2 - Отчёт по выборке.
                    3 - Экспорт кошелька в JSON.
                    4 - Импорт кошелька из JSON.
                    5 - Help.
                    """);
            int action = FinanceScannerUtil.scanLimitedInt(scanner, 0, 5);
            if (action == 0) {
                break;
            }
            if (action == 1) {
                showReport(user, scanner);
                continue;
            }
            if (action == 2) {
                showBorderedReport(user, scanner);
                continue;
            }
            if (action == 3) {
                exportJson(user, scanner);
                continue;
            }
            if (action == 4) {
                importJson(user, scanner);
            }
            if (action == 5) {
                System.out.println(HELP);
            }
        }
    }

    private static void importJson(UserProxy user, Scanner scanner) {
        try {
            System.out.println(WRITE_PATH_TO_JSON);
            String path = FinanceScannerUtil.scanNoEmptyString(scanner);
            Path file = Path.of(path);
            Wallet restored;
            try (Reader reader = Files.newBufferedReader(file)) {
                restored = FinanceFileUtil.OBJECT_MAPPER.readValue(reader, Wallet.class);
                if (restored == null) {
                    throw new IOException(FILE_IS_EMPTY);
                }
            } catch (JsonProcessingException e) {
                throw new RuntimeException(JSON_IS_NOT_CORRECT + path, e);
            }
            validate(restored, user.getUserId());
            System.out.println(REPLACE_WALLET);
            String confirm = scanner.nextLine().strip();
            if (confirm.equalsIgnoreCase(YES)) {
                user.setWallet(restored);
                System.out.println(WALLET_IMPORTED);
            } else {
                System.out.println(IMPORT_CANCELED);
            }
        } catch (Exception e) {
            System.out.println(JSON_IMPORT_ERROR.formatted(e.getMessage()));
        }
    }

    public static void validate(Wallet wallet, UUID ownerId) {
        if (wallet == null || !ownerId.equals(wallet.getOwnerId())
                || wallet.getCategories() == null || wallet.getOperations() == null) {
            throw new IllegalArgumentException(JSON_FORMAT_EXCEPTION);
        }
        Set<UUID> categories = new HashSet<>();
        Map<OperationType, Set<String>> names = new EnumMap<>(OperationType.class);
        for (Category category : wallet.getCategories()) {
            if (category == null || category.getId() == null || !categories.add(category.getId())
                    || category.getType() == null || category.getName() == null || category.getName().isBlank()
                    || !category.getName().equals(category.getName().strip())
                    || !names.computeIfAbsent(category.getType(), key -> new TreeSet<>(String.CASE_INSENSITIVE_ORDER))
                    .add(category.getName())) {
                throw new IllegalArgumentException(INCORRECT_FILE_CATEGORY);
            }
            if (category.getLimit() != null) {
                if (category.getType() == OperationType.INCOME) {
                    throw new IllegalArgumentException(FILE_LIMIT);
                }
                checkAmount(category.getLimit(), true);
            }
        }
        Set<UUID> operations = new HashSet<>();
        for (Operation operation : wallet.getOperations()) {
            if (operation == null || operation.getId() == null || !operations.add(operation.getId())
                    || !categories.contains(operation.getCategoryId())) {
                throw new IllegalArgumentException(INCORRECT_OPERATION_IN_FILE);
            }
            checkAmount(operation.getAmount(), false);
            if (operation.getDate() == null) {
                throw new IllegalArgumentException(OPEARATION_WITHOUT_DATE);
            }
        }
    }

    private static void checkAmount(BigDecimal value, boolean allowZero) {
        if (value == null || value.scale() > 2 || value.scale() < 0 || value.signum() < 0
                || (!allowZero && value.signum() == 0)) {
            throw new IllegalArgumentException(allowZero ? INCORRECT_LIMIT : INCORRECT_AMOUNT);
        }
    }

    private static void exportJson(UserProxy user, Scanner scanner) {
        try {
            System.out.println(WRITE_NEW_FILE_PATH);
            String stringPath = FinanceScannerUtil.scanNoEmptyString(scanner);
            Path path = Path.of(stringPath);
            String json = FinanceFileUtil.OBJECT_MAPPER.writeValueAsString(user.getWallet());
            if (path.toAbsolutePath().normalize().startsWith(FinanceFileUtil.USERS.toAbsolutePath().normalize())) {
                System.out.println(FILE_PATH_TO_USERS_PACKAGE);
                return;
            }
            if (FinanceFileUtil.isFilePresent(path)) {
                System.out.println(FILE_ALREADY_EXISTS);
                return;
            }
            FinanceFileUtil.writeFile(path, json);
            System.out.println(FILE_SAVED.formatted(path));
        } catch (Exception e) {
            System.out.println(JSON_EXPORT_ERROR.formatted(e.getMessage()));
        }
    }

    private static void showReport(UserProxy user, Scanner scanner) {
        String report = getReport(user, new ArrayList<>(), null, null);
        showReport(report, scanner);
    }

    private static void showBorderedReport(UserProxy user, Scanner scanner) {
        List<Category> categories = user.getWalletCategories();
        if (categories.isEmpty()) {
            System.out.println(CATEGORY_NOT_FOUND.formatted(""));
            return;
        }
        Optional<List<UUID>> optionalSelected = selectCategories(user, scanner);
        List<UUID> selected = optionalSelected.orElse(new ArrayList<>());
        System.out.print(PERIOD_START_DATE);
        LocalDate from = FinanceScannerUtil.scanLocalDate(scanner);
        System.out.print(PERIOD_END_DATE);
        LocalDate to = FinanceScannerUtil.scanLocalDate(scanner);
        if (from.isAfter(to)) {
            System.out.println(DATE_START_IS_AFTER_END);
            return;
        }
        String report = getReport(user, selected, from, to);
        showReport(report, scanner);
    }

    private static Optional<List<UUID>> selectCategories(UserProxy user, Scanner scanner) {
        List<Category> selectedCategory = new ArrayList<>();
        while (true) {
            System.out.print("""
                    Выберите действие:
                    0 - Закончить выбор категорий (сформируется полный отчет, если не выбрано ни одной).
                    1 - Добавить категорию.
                    На данный момент выбрано:
                    """);
            if (selectedCategory.isEmpty()) {
                System.out.println(NO_ONE);
            }
            selectedCategory.forEach(x -> System.out.println(x.getName()));
            int action = FinanceScannerUtil.scanLimitedInt(scanner, 0, 1);
            if (action == 0) {
                break;
            }
            if (action == 1) {
                Optional<Category> optionalCategory = FinanceCategoryService.getCategory(user, scanner, null);
                if (optionalCategory.isEmpty()) {
                    return Optional.empty();
                }
                Category category = optionalCategory.get();
                selectedCategory.add(category);
            }
        }
        return Optional.of(selectedCategory.stream().map(Category::getId).toList());
    }

    private static void showReport(String report, Scanner scanner) {
        if (report.isEmpty()) {
            System.out.println(DATA_NOT_FOUND);
            return;
        }
        System.out.println("""
                Выводим отчет в :
                0. Возврат в меню отчетов и файлов.
                1 - В терминал.
                2 - В текстовый файл.
                """);
        int action = FinanceScannerUtil.scanLimitedInt(scanner, 0, 2);
        if (action == 0) {
            return;
        }
        if (action == 1) {
            System.out.print(report);
        }
        if (action == 2) {
            writeInFile(report, scanner);
        }
    }

    private static void writeInFile(String report, Scanner scanner) {
        try {
            System.out.println(WRITE_NEW_FILE_PATH);
            String stringPath = FinanceScannerUtil.scanNoEmptyString(scanner);
            Path path = Path.of(stringPath);
            if (path.toAbsolutePath().normalize().startsWith(FinanceFileUtil.USERS.toAbsolutePath().normalize())) {
                System.out.println(FILE_PATH_TO_USERS_PACKAGE);
                return;
            }
            FinanceFileUtil.writeFile(path, report);
            System.out.println(REPORT_SAVED);
        } catch (Exception e) {
            System.out.println(JSON_EXPORT_ERROR.formatted(e.getMessage()));
        }
    }

    private static String getReport(UserProxy user, List<UUID> selected, LocalDate from, LocalDate to) {
        Map<UUID, BigDecimal> all = FinanceWalletService.getTotalsForCategoriesId(user, null, null);
        Map<UUID, BigDecimal> filtered = from == null && to == null ? all : FinanceWalletService.getTotalsForCategoriesId(user, from, to);
        StringBuilder result = new StringBuilder();
        if (from != null || to != null || !selected.isEmpty()) {
            result.append(REPORT_FOR_PERIOD.formatted(from, to));
        }
        result.append(getTextOfSumCategoriesByOperationType(filtered, selected, OperationType.INCOME, user));
        result.append(getTextOfSumCategoriesByOperationType(filtered, selected, OperationType.OUTCOME, user));
        result.append(ALL_TIME_BALANCE);
        result.append(bigDecimalToString(FinanceWalletService.getBalanceForOperations(user, all)));
        result.append(RUB);
        result.append(ALL_TIME_BUDGET);
        result.append(REPORT_ROW_FORMAT.formatted(CATEGORY, SPEND, LIMIT, REMAINS, CONDITION));
        result.append(showCategoriesInfo(user, all));
        return result.toString();
    }

    private static StringBuilder showCategoriesInfo(UserProxy user, Map<UUID, BigDecimal> all) {
        StringBuilder result = new StringBuilder();
        for (Category category : user.getWalletCategoriesByType(OperationType.OUTCOME)) {
            BigDecimal spent = all.getOrDefault(category.getId(), BigDecimal.ZERO);
            BigDecimal limit = category.getLimit();
            result.append(REPORT_ROW_FORMAT.formatted(
                    category.getName(),
                    bigDecimalToString(spent),
                    limit == null ? UNDERLINING : bigDecimalToString(limit),
                    limit == null ? UNDERLINING : bigDecimalToString(limit.subtract(spent)),
                    state(spent, limit)));
        }
        return result;
    }

    private static StringBuilder getTextOfSumCategoriesByOperationType(Map<UUID, BigDecimal> filtered,
                                                                       List<UUID> selected, OperationType operationType,
                                                                       UserProxy user) {
        StringBuilder result = new StringBuilder();
        result.append(OF_CATEGORY.formatted(operationType.getTitle()));
        BigDecimal total = BigDecimal.ZERO;
        for (Category category : user.getWalletCategoriesByType(operationType)) {
            if (!selected.isEmpty() && !selected.contains(category.getId())) {
                continue;
            }
            BigDecimal sum = filtered.getOrDefault(category.getId(), BigDecimal.ZERO);
            String note = sum.signum() == 0 ? HAVE_NOT_OPERATION : "";
            result.append(REPORT_CATEGORY_FORMAT.formatted(category.getName(), bigDecimalToString(sum), note));
            total = total.add(sum);
        }
        if (operationType == OperationType.INCOME) {
            result.append(ALL_TIME_INCOME);
        }
        if (operationType == OperationType.OUTCOME) {
            result.append(ALL_TIME_OUTCOME);
        }
        result.append(bigDecimalToString(total)).append(" ₽\n\n");
        return result;
    }

    public static String state(BigDecimal spent, BigDecimal limit) {
        if (limit == null) {
            return UNLIMITED;
        }
        int comparison = spent.compareTo(limit);
        int warnComparison = spent.compareTo(limit.multiply(new BigDecimal(PERCENT_FOR_WARNING)));
        if (warnComparison >= 0 && comparison < 0) {
            return WARNING;
        }
        if (comparison < 0) {
            return AVAILABLE;
        }
        if (comparison == 0) {
            return USED;
        }
        return EXCEEDED;
    }
}
