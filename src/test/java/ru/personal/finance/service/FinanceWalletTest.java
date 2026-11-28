package ru.personal.finance.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import ru.personal.finance.common.*;
import ru.personal.finance.proxy.UserProxy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class FinanceWalletTest {
    private final User user = new User("test", new byte[48]);
    private final Wallet wallet = user.getWallet();
    private final UserProxy proxy = new UserProxy(user);
    private final Category food = new Category(OperationType.OUTCOME, "Еда");
    private final LocalDate day = LocalDate.of(2026, 11, 20);

    @ParameterizedTest
    @CsvSource({"79.99,Есть остаток", "80,Приближается лимит", "99.99,Приближается лимит",
            "100,Исчерпан", "100.01,Превышен"})
    void classifiesBudgetAtBoundary(BigDecimal spent, String expected) {
        assertEquals(expected, FinanceReportService.state(spent, new BigDecimal("100")));
    }

    @Test
    void categoryWithoutLimitIsUnlimited() {
        assertEquals("Не ограничен", FinanceReportService.state(BigDecimal.TEN, null));
    }

    @Test
    void includesBothEndsOfPeriodAndExcludesNeighbouringDays() {
        wallet.getCategories().add(food);
        for (int offset = -1; offset <= 2; offset++) {
            wallet.getOperations().add(new Operation(food.getId(), BigDecimal.TEN, day.plusDays(offset)));
        }
        assertEquals(Map.of(food.getId(), new BigDecimal("20")),
                FinanceWalletService.getTotalsForCategoriesId(proxy, day, day.plusDays(1)));
    }

    @Test
    void subtractsExpensesAndKeepsKopecks() {
        Category salary = new Category(OperationType.INCOME, "Зарплата");
        wallet.getCategories().add(food);
        wallet.getCategories().add(salary);
        wallet.getOperations().add(new Operation(food.getId(), new BigDecimal("0.21"), day));
        wallet.getOperations().add(new Operation(salary.getId(), new BigDecimal("100.20"), day));
        assertEquals(new BigDecimal("99.99"), FinanceWalletService.getBalanceForOperations(
                proxy, FinanceWalletService.getTotalsForCategoriesId(proxy, null, null)));
    }

    @Test
    void rejectsForeignSnapshot() {
        assertThrows(IllegalArgumentException.class, () -> FinanceReportService.validate(wallet, UUID.randomUUID()));
    }

    @Test
    void rejectsMissingDate() {
        wallet.getCategories().add(food);
        wallet.getOperations().add(new Operation(food.getId(), BigDecimal.ONE, null));
        assertThrows(IllegalArgumentException.class, () -> FinanceReportService.validate(wallet, user.getId()));
    }

    @Test
    void rejectsUnknownCategoryInSnapshot() {
        wallet.getOperations().add(new Operation(food.getId(), BigDecimal.ONE, day));
        assertThrows(IllegalArgumentException.class, () -> FinanceReportService.validate(wallet, user.getId()));
    }

    @Test
    void rejectsDuplicateCategoryNamesIgnoringCase() {
        wallet.getCategories().add(food);
        wallet.getCategories().add(new Category(OperationType.OUTCOME, "еда"));
        assertThrows(IllegalArgumentException.class, () -> FinanceReportService.validate(wallet, user.getId()));
    }

    @Test
    void rejectsBudgetForIncome() {
        Category income = new Category(OperationType.INCOME, "Бонус");
        income.setLimit(BigDecimal.TEN);
        wallet.getCategories().add(income);
        assertThrows(IllegalArgumentException.class, () -> FinanceReportService.validate(wallet, user.getId()));
    }

    @Test
    void rejectingForeignCategoryPreservesWalletAndVersion() {
        int version = wallet.getVersion();
        assertThrows(IllegalArgumentException.class, () -> proxy.addWalletOperation(food, BigDecimal.ONE, day));
        assertEquals(version, wallet.getVersion());
        assertTrue(wallet.getOperations().isEmpty());
    }

    @Test
    void changingReturnedCategoryDoesNotRenameOriginal() {
        wallet.getCategories().add(food);
        proxy.getWalletCategories().getFirst().setName("Продукты");
        assertEquals("Еда", food.getName());
    }
}
