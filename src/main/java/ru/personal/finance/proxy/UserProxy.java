package ru.personal.finance.proxy;

import lombok.AllArgsConstructor;
import ru.personal.finance.common.*;
import ru.personal.finance.mapper.UserMapper;
import ru.personal.finance.service.FinanceReportService;
import ru.personal.finance.service.FinanceWalletService;
import ru.personal.finance.util.FinanceFileUtil;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static ru.personal.finance.service.FinanceWalletService.bigDecimalToString;

@AllArgsConstructor
public class UserProxy {

    public static final String ALL_TIME_BALANCE = "Баланс за всё время: %s ₽";

    public static final String NEW_STATUS = "Статус категории %s после изменения - %s";

    public static final String OUTCOME_WARNING = "Внимание Расходы превышают Доходы!!!";

    public static final String CATEGORY_NOT_FOUND_ERROR_MESSAGE = "Категория «%s» не найдена в кошельке";

    private final User user;

    public UUID getUserId() {
        UUID userId = user.getId();
        return new UUID(userId.getMostSignificantBits(), userId.getLeastSignificantBits());
    }

    public String getUserLogin() {
        return user.getLogin();
    }

    public byte[] getUserPassword() {
        return user.getPassword().clone();
    }

    public Wallet getWallet() {
        return UserMapper.INSTANCE.copyWallet(user.getWallet());
    }

    public List<Category> getWalletCategories() {
        Wallet copyWallet = UserMapper.INSTANCE.copyWallet(user.getWallet());
        return copyWallet.getCategories();
    }

    public List<Operation> getWalletOperations() {
        Wallet copyWallet = UserMapper.INSTANCE.copyWallet(user.getWallet());
        return copyWallet.getOperations();
    }

    public List<Category> getWalletCategoriesByType(OperationType type) {
        Wallet copyWallet = UserMapper.INSTANCE.copyWallet(user.getWallet());
        return new ArrayList<>(copyWallet.getCategories()).stream()
                .filter(x -> {
                    if (type == null) {
                        return true;
                    }
                    return x.getType().equals(type);
                }).toList();
    }

    public void addWalletOperation(Category category, BigDecimal amount, LocalDate date) {
        Wallet wallet = user.getWallet();
        Wallet oldWallet = UserMapper.INSTANCE.copyWallet(wallet);
        Category walletCategory = wallet.getCategories()
                .stream()
                .filter(x -> x.getId().equals(category.getId()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(CATEGORY_NOT_FOUND_ERROR_MESSAGE + category.getName()));
        try {
            Operation operation = new Operation(category.getId(), amount, date);
            wallet.getOperations().add(operation);
            wallet.setVersion(wallet.getVersion() + 1);
            FinanceFileUtil.updateUserFile(user);
        } catch (Exception e) {
            user.setWallet(oldWallet);
            FinanceFileUtil.updateUserFile(user);
            throw e;
        }
        showCategoryStatus(walletCategory);
    }

    public void addWalletCategory(OperationType type, String categoryName) {
        Wallet oldWallet = UserMapper.INSTANCE.copyWallet(user.getWallet());
        try {
            Wallet wallet = user.getWallet();
            wallet.getCategories().add(new Category(type, categoryName));
            wallet.setVersion(wallet.getVersion() + 1);
            FinanceFileUtil.updateUserFile(user);
        } catch (Exception e) {
            user.setWallet(oldWallet);
            FinanceFileUtil.updateUserFile(user);
            throw e;
        }
    }

    public void updateWalletCategoryName(Category category, String categoryName) {
        Wallet oldWallet = UserMapper.INSTANCE.copyWallet(user.getWallet());
        try {
            Wallet wallet = user.getWallet();
            Category walletCategory = wallet.getCategories()
                    .stream()
                    .filter(x -> x.getId().equals(category.getId()))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException(CATEGORY_NOT_FOUND_ERROR_MESSAGE + category.getName()));
            walletCategory.setName(categoryName);
            wallet.setVersion(wallet.getVersion() + 1);
            FinanceFileUtil.updateUserFile(user);
        } catch (Exception e) {
            user.setWallet(oldWallet);
            FinanceFileUtil.updateUserFile(user);
            throw e;
        }
    }

    public void updateWalletLimit(Category category, BigDecimal limitAmount) {
        Wallet wallet = user.getWallet();
        Wallet oldWallet = UserMapper.INSTANCE.copyWallet(wallet);
        Category walletCategory = wallet.getCategories()
                .stream()
                .filter(x -> x.getId().equals(category.getId()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(CATEGORY_NOT_FOUND_ERROR_MESSAGE + category.getName()));
        try {
            walletCategory.setLimit(limitAmount);
            wallet.setVersion(wallet.getVersion() + 1);
            FinanceFileUtil.updateUserFile(user);
        } catch (Exception e) {
            user.setWallet(oldWallet);
            FinanceFileUtil.updateUserFile(user);
            throw e;
        }
        showCategoryStatus(walletCategory);
    }

    public void setWallet(Wallet wallet) {
        Wallet oldWallet = UserMapper.INSTANCE.copyWallet(user.getWallet());
        try {
            user.setWallet(wallet);
            FinanceFileUtil.updateUserFile(user);
        } catch (Exception e) {
            user.setWallet(oldWallet);
            FinanceFileUtil.updateUserFile(user);
            throw e;
        }
    }

    private void showCategoryStatus(Category category) {
        Map<UUID, BigDecimal> all = FinanceWalletService.getTotalsForCategoriesId(this, null, null);
        if (category.getType() != OperationType.OUTCOME) {
            return;
        }
        BigDecimal spent = all.getOrDefault(category.getId(), BigDecimal.ZERO);
        BigDecimal limit = category.getLimit();
        String state = FinanceReportService.state(spent, limit);
        System.out.println(NEW_STATUS.formatted(category.getName(), state));
        BigDecimal fullAmount = FinanceWalletService.getBalanceForOperations(this, all);
        if (fullAmount.compareTo(BigDecimal.ZERO) < 0) {
            System.out.println(OUTCOME_WARNING);
        }
        System.out.println(ALL_TIME_BALANCE.formatted(bigDecimalToString(fullAmount)));
    }
}
