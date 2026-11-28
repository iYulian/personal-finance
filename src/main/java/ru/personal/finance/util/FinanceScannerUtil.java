package ru.personal.finance.util;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Scanner;
import java.util.stream.Collectors;

public class FinanceScannerUtil {

    public static final String BIG_DECIMAL_REGEX = "[0-9]+([.,][0-9]{1,2})?";

    public static final String WRITE_AMOUNT = "Введите сумму больше нуля";

    public static final String ZERO_OR_LESS_AMOUNT_EX = "Сумма должна быть больше 0";

    public static final String EMPTY_STRING_EX = "Введенное значение не должно быть пустым";

    public static final String BIG_DECIMAL_FORMAT_EX = "Сумма должна быть формата 0.00. Например 1234.56";

    public static final String SCAN_INT_EX = "Необходимо выбрать числовое значение от %s до %s включительно";

    public static final String SCAN_INT_IN_EX = "Необходимо выбрать числовые значения из списка %s";

    public static final String WRITE_LOCAL_DATE_EX = "Введите дату в формате ГГГГ-ММ-ДД, например 2026-10-01.";

    public static final String WRITE_LOCAL_DATE = "Введите дату ГГГГ-ММ-ДД или нажмите Enter для сегодняшней даты:";

    public static int scanLimitedInt(Scanner scanner, int minInt, int maxInt) {
        while (true) {
            try {
                String scanned = scanner.nextLine().strip();
                int scannedInt = Integer.parseInt(scanned);
                if (scannedInt < minInt || scannedInt > maxInt) {
                    System.out.println(SCAN_INT_EX.formatted(minInt, maxInt));
                    continue;
                }
                return scannedInt;
            } catch (NumberFormatException e) {
                System.out.println(SCAN_INT_EX.formatted(minInt, maxInt));
            }
        }
    }

    public static int scanLimitedInt(Scanner scanner, List<Integer> ints) {
        while (true) {
            try {
                String scanned = scanner.nextLine().strip();
                int scannedInt = Integer.parseInt(scanned);
                if (!ints.contains(scannedInt)) {
                    System.out.println(SCAN_INT_IN_EX.formatted(ints.stream().map(Object::toString).collect(Collectors.joining(", "))));
                    continue;
                }
                return scannedInt;
            } catch (NumberFormatException e) {
                System.out.println(SCAN_INT_IN_EX.formatted(ints.stream().map(Object::toString).collect(Collectors.joining(", "))));
            }
        }
    }

    public static BigDecimal scanBigDecimalAmount(Scanner scanner) {
        System.out.println(WRITE_AMOUNT);
        while (true) {
            String scanned = scanner.nextLine().strip();
            if (!scanned.matches(BIG_DECIMAL_REGEX)) {
                System.out.println(BIG_DECIMAL_FORMAT_EX);
                continue;
            }
            String amountString = scanned.replace(",", ".");
            BigDecimal amount = new BigDecimal(amountString);
            if (amount.compareTo(BigDecimal.ZERO) <= 0) {
                System.out.println(ZERO_OR_LESS_AMOUNT_EX);
                continue;
            }
            return amount;
        }
    }

    public static LocalDate scanLocalDate(Scanner scanner) {
        System.out.println(WRITE_LOCAL_DATE);
        while (true) {
            String scanned = scanner.nextLine().strip();
            if (scanned.isEmpty()) {
                return LocalDate.now();
            }
            try {
                return LocalDate.parse(scanned);
            } catch (DateTimeParseException e) {
                System.out.println(WRITE_LOCAL_DATE_EX);
            }
        }
    }

    public static String scanNoEmptyString(Scanner scanner) {
        while (true) {
            String scanned = scanner.nextLine().strip();
            if (scanned.isEmpty()) {
                System.out.println(EMPTY_STRING_EX);
                continue;
            }
            return scanned;
        }
    }
}
