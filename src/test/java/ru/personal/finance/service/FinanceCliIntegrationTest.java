package ru.personal.finance.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.*;

class FinanceCliIntegrationTest {
    @TempDir
    Path directory;

    @Test
    void restoresReferenceReportAfterRestart() throws Exception {
        run("2", "ivan", "pass", "2", "1",
                "2", "Зарплата", "2", "Бонус", "3", "Еда", "3", "Развлечения",
                "3", "Коммунальные услуги", "3", "Такси",
                "5", "0", "4000", "5", "1", "3000", "5", "2", "2500", "0",
                "2", "0", "20000", "", "2", "0", "40000", "", "2", "1", "3000", "",
                "3", "0", "300", "", "3", "0", "500", "", "3", "1", "3000", "",
                "3", "2", "3000", "", "3", "3", "1500", "", "0", "0");
        run("1", "ivan", "pass", "2", "5", "1", "2", "report.txt", "0", "0", "0");
        String report = Files.readString(directory.resolve("report.txt"));
        assertTrue(report.contains("Общий доход: 63000,00 ₽"), report);
        assertTrue(report.contains("Общие расходы: 8300,00 ₽"), report);
        assertTrue(report.contains("Баланс за всё время: 54700,00 ₽"), report);
        assertTrue(report.contains("-500,00  Превышен"), report);
    }

    @Test
    void filtersBySeveralCategoriesAndPeriodWithoutCountingDuplicates() throws Exception {
        run("2", "ivan", "pass", "2", "1", "3", "Еда", "3", "Такси", "3", "Книги", "0",
                "3", "0", "300", "2026-11-01", "3", "1", "1500", "2026-11-30",
                "3", "2", "900", "2026-11-15", "3", "0", "500", "2026-12-01",
                "5", "2", "1", "0", "1", "0", "1", "1", "0", "2026-11-01", "2026-11-30",
                "2", "november.txt", "0", "0", "0");
        String report = Files.readString(directory.resolve("november.txt"));
        assertTrue(report.contains("Общие расходы: 1800,00 ₽"), report);
        assertTrue(report.contains("Баланс за всё время: -3200,00 ₽"), report);
    }

    @Test
    void restoresExportedSnapshotWithoutDuplicatingOperations() throws Exception {
        run("2", "ivan", "pass", "2", "1", "3", "Еда", "0", "3", "0", "125,50", "",
                "5", "3", "wallet.json", "0", "3", "0", "90", "",
                "5", "4", "wallet.json", "да", "4", "wallet.json", "да",
                "1", "2", "restored.txt", "0", "0", "0");
        assertTrue(Files.readString(directory.resolve("restored.txt")).contains("Общие расходы: 125,50 ₽"));
    }

    @Test
    void warnsAboutBothCategoryAndBalanceOnSameExpense() throws Exception {
        String output = run("2", "ivan", "pass", "2", "1", "3", "Еда", "5", "0", "100",
                "0", "3", "0", "120", "", "0", "0");
        assertTrue(output.contains("Превышен"), output);
        assertTrue(output.contains("Расходы превышают Доходы"), output);
        assertTrue(output.contains("Баланс за всё время: -120,00 ₽"), output);
    }

    @Test
    void refusesWrongPasswordAndKeepsSecondWalletEmpty() throws Exception {
        run("2", "ivan", "pass", "2", "1", "3", "Еда", "0", "3", "0", "100", "", "0", "0");
        String output = run("1", "ivan", "wrong", "2", "anna", "other", "2", "5", "1", "2",
                "second.txt", "0", "0", "0");
        assertTrue(output.contains("Неверный логин или пароль"), output);
        String report = Files.readString(directory.resolve("second.txt"));
        assertTrue(report.contains("Общие расходы: 0,00 ₽"), report);
        assertFalse(report.contains("Еда"), report);
    }

    private String run(String... lines) throws Exception {
        Path input = Files.createTempFile(directory, "input-", ".txt");
        Path output = Files.createTempFile(directory, "output-", ".txt");
        Files.write(input, java.util.List.of(lines), UTF_8);
        String classpath = System.getProperty("surefire.test.class.path", System.getProperty("java.class.path"));
        Path java = Path.of(System.getProperty("java.home"), "bin", "java");
        Process process = new ProcessBuilder(java.toString(), "-Dfile.encoding=UTF-8", "-Dstdin.encoding=UTF-8",
                "-Dstdout.encoding=UTF-8", "-cp", classpath, FinanceMainMenu.class.getName())
                .directory(directory.toFile()).redirectInput(input.toFile()).redirectErrorStream(true)
                .redirectOutput(output.toFile()).start();
        try {
            assertTrue(process.waitFor(30, TimeUnit.SECONDS), "Программа не завершилась за 30 секунд");
            String transcript = Files.readString(output, UTF_8);
            assertEquals(0, process.exitValue(), transcript);
            return transcript;
        } finally {
            if (process.isAlive()) {
                process.destroyForcibly().waitFor();
            }
        }
    }
}
