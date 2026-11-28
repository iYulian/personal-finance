package ru.personal.finance.service;

import ru.personal.finance.common.User;
import ru.personal.finance.exception.PasswordInvalidException;
import ru.personal.finance.exception.UserActionException;
import ru.personal.finance.proxy.UserProxy;
import ru.personal.finance.util.FinanceFileUtil;
import ru.personal.finance.util.FinanceScannerUtil;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Scanner;

public class FinanceUserService {

    public static final String HELP = """
            ВХОД И РЕГИСТРАЦИЯ
            
            1 — Войти. Введите логин и пароль существующего пользователя.
            2 — Зарегистрироваться. Придумайте свободный логин и пароль.
                После регистрации откроется главное меню нового пользователя.
            0 — Вернуться к текущему пользователю. Если вы ещё не вошли в аккаунт,
                приложение завершит работу.
            
            Каждому пользователю принадлежит свой кошелёк. Чтобы продолжить работу
            с ранее внесёнными операциями, войдите под тем же логином.
            При запросе логина введите 0, если хотите отменить вход или регистрацию.
            """;

    private static final SecureRandom RANDOM = new SecureRandom();

    public static final String ALGORITHM = "PBKDF2WithHmacSHA256";

    public static final String ZERO_STRING = "0";

    public static final String WRITE_PASSWORD = "Введите пароль";

    public static final String WRITE_LOGIN = "Введите логин; 0 — отмена";

    public static final String WRITE_NEW_PASSWORD = "Придумайте пароль для пользователя";

    public static final String WRITE_NEW_LOGIN = "Введите логин для регистрации; 0 — отмена";

    public static final String PASSWORD_PROCESS_ERROR_MESSAGE = "Не удалось обработать пароль";

    public static final String INVALID_LOGIN_OR_PASSWORD_ERROR_MESSAGE = "Неверный логин или пароль";

    public static final String LOGIN_NOT_FOUND = "Нет пользователя с логином - %s. Попробуйте снова";

    public static final String USER_ALREADY_EXISTS_ERROR_MESSAGE = "Пользователь с логином %s уже существует";

    public static final String NO_REGISTERED_USERS = "Нет зарегистрированных пользователей. Зарегистрируйте нового";

    public static final String USER_LOGIN_EXCEPTION_MESSAGE = "Ошибка при попытке залогинить пользователя. Ошибка - %s";

    public static final String USER_REGISTRATION_EXCEPTION_MESSAGE = "Ошибка при попытке зарегистрировать нового пользователя. Ошибка - %s";

    public static UserProxy userMenu(UserProxy user, Scanner scanner) {
        while (true) {
            System.out.println("""
                    Выберите действие:
                    0 - Возврат в главное меню (выход если нет активного пользователя).
                    1 - Залогиниться под существующем пользователем.
                    2 - Зарегистрировать нового пользователя и переключиться на него.
                    3 - Help.
                    """);
            if (user == null) {
                System.out.println("Нет активного пользователя");
            } else {
                System.out.println("Текущий пользователь %s".formatted(user.getUserLogin()));
            }
            int action = FinanceScannerUtil.scanLimitedInt(scanner, 0, 3);
            if (action == 0) {
                return user;
            }
            if (action == 1) {
                try {
                    UserProxy selectedUser = loginUser(scanner);
                    if (selectedUser != null) {
                        user = selectedUser;
                    }
                } catch (Exception e) {
                    System.out.println(USER_LOGIN_EXCEPTION_MESSAGE.formatted(e.getMessage()));
                    continue;
                }
            }
            if (action == 2) {
                try {
                    UserProxy selectedUser = registerUser(scanner);
                    if (selectedUser != null) {
                        user = selectedUser;
                    } else {
                        continue;
                    }
                } catch (Exception e) {
                    System.out.println(USER_REGISTRATION_EXCEPTION_MESSAGE.formatted(e.getMessage()));
                    continue;
                }
            }
            if (action == 3) {
                System.out.println(HELP);
                continue;
            }
            return user;
        }
    }

    private static UserProxy registerUser(Scanner scanner) {
        System.out.println(WRITE_NEW_LOGIN);
        String login = FinanceScannerUtil.scanNoEmptyString(scanner);
        if (login.equals(ZERO_STRING)) {
            return null;
        }
        if (FinanceFileUtil.isUserFilePresent(login)) {
            throw new UserActionException(USER_ALREADY_EXISTS_ERROR_MESSAGE.formatted(login));
        }
        System.out.println(WRITE_NEW_PASSWORD);
        char[] password = FinanceScannerUtil.scanNoEmptyString(scanner).toCharArray();

        return registerUser(login, password);
    }

    private static UserProxy registerUser(String login, char[] password) {
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        byte[] hash = hashPassword(password, salt);
        byte[] passwordBytes = new byte[salt.length + hash.length];
        System.arraycopy(salt, 0, passwordBytes, 0, salt.length);
        System.arraycopy(hash, 0, passwordBytes, salt.length, hash.length);

        User user = new User(login, passwordBytes);
        FinanceFileUtil.updateUserFile(user);
        return new UserProxy(user);
    }

    private static byte[] hashPassword(char[] password, byte[] salt) {
        PBEKeySpec spec = new PBEKeySpec(password, salt, 600000, 256);
        try {
            return SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(PASSWORD_PROCESS_ERROR_MESSAGE, e);
        } finally {
            spec.clearPassword();
        }
    }

    private static UserProxy loginUser(Scanner scanner) {
        if (!FinanceFileUtil.hasAnyUsers()) {
            throw new UserActionException(NO_REGISTERED_USERS);
        }
        String login = scanExistingUserLogin(scanner);
        if (login == null) {
            return null;
        }
        System.out.println(WRITE_PASSWORD);
        char[] password = FinanceScannerUtil.scanNoEmptyString(scanner).toCharArray();
        UserProxy user = loginUser(login, password);
        FinanceReportService.validate(user.getWallet(), user.getUserId());
        return user;
    }

    private static UserProxy loginUser(String login, char[] password) {
        UserProxy user = FinanceFileUtil.getUser(login);
        if (user == null) {
            throw new PasswordInvalidException(INVALID_LOGIN_OR_PASSWORD_ERROR_MESSAGE);
        }
        byte[] passwordBytes = user.getUserPassword();
        byte[] salt = Arrays.copyOf(passwordBytes, 16);
        byte[] expected = Arrays.copyOfRange(passwordBytes, 16, passwordBytes.length);
        if (!MessageDigest.isEqual(hashPassword(password, salt), expected)) {
            throw new PasswordInvalidException(INVALID_LOGIN_OR_PASSWORD_ERROR_MESSAGE);
        }
        return user;
    }

    private static String scanExistingUserLogin(Scanner scanner) {
        System.out.println(WRITE_LOGIN);
        while (true) {
            String scanned = scanner.nextLine().strip();
            if (scanned.equals(ZERO_STRING)) {
                return null;
            }
            if (!FinanceFileUtil.isUserFilePresent(scanned)) {
                System.out.println(LOGIN_NOT_FOUND.formatted(scanned));
                continue;
            }
            return scanned;
        }
    }
}
