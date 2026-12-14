package ru.spbgut.expenses;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.spbgut.expenses.model.Category;
import ru.spbgut.expenses.model.Expense;
import ru.spbgut.expenses.service.ExpenseService;
import ru.spbgut.expenses.storage.ExpenseStorage;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Проверяем сервис: добавление, фильтры, подсчёты и чтение файла.
 */
class ExpenseServiceTest {

    private static final LocalDate DAY1 = LocalDate.of(2026, 11, 1);
    private static final LocalDate DAY2 = LocalDate.of(2026, 11, 2);

    @TempDir
    Path tempDir;

    private ExpenseService service;

    @BeforeEach
    void setUp() throws IOException {
        service = new ExpenseService(new ExpenseStorage(tempDir.resolve("e.csv")));
        service.add("300", Category.FOOD, DAY1);
        service.add("100,5", Category.FOOD, DAY2);
        service.add("100", Category.HEALTH, DAY1);
    }

    @Test
    void testParseAmount() {
        assertEquals(new BigDecimal("12.50"), ExpenseService.parseAmount("12,5"));
        assertEquals(new BigDecimal("12.50"), ExpenseService.parseAmount(" 12.5 "));
        assertEquals(new BigDecimal("1000.00"), ExpenseService.parseAmount("1 000"));
        assertEquals(new BigDecimal("0.01"), ExpenseService.parseAmount("0.005"));
    }

    @Test
    void testParseAmountErrors() {
        String[] bad = {"", "   ", "abc", "0", "-5", "0.0001", "NaN", "5d", "0x10", "1.2.3", "99999999999999"};
        for (String s : bad) {
            assertThrows(IllegalArgumentException.class, () -> ExpenseService.parseAmount(s), "сумма: " + s);
        }
        assertThrows(IllegalArgumentException.class, () -> ExpenseService.parseAmount(null));
    }

    @Test
    void testMaxAmount() {
        assertEquals(new BigDecimal("999999999.99"), ExpenseService.parseAmount("999999999.99"));
        // эти суммы после округления доходят до границы, поэтому должны отклоняться
        assertThrows(IllegalArgumentException.class, () -> ExpenseService.parseAmount("1000000000"));
        assertThrows(IllegalArgumentException.class, () -> ExpenseService.parseAmount("999999999.995"));
        assertThrows(IllegalArgumentException.class, () -> ExpenseService.parseAmount("999999999.999"));
    }

    @Test
    void testMaxAmountIsSavedAndLoaded() throws IOException {
        // самая большая допустимая трата не должна пропадать после перезапуска
        service.add("999999999.99", Category.GIFTS, DAY1);
        ExpenseService other = new ExpenseService(new ExpenseStorage(tempDir.resolve("e.csv")));
        assertEquals(4, other.getAll().size());
    }

    @Test
    void testAddWithoutCategoryOrDate() {
        assertThrows(IllegalArgumentException.class, () -> service.add("10", null, DAY1));
        assertThrows(IllegalArgumentException.class, () -> service.add("10", Category.FOOD, null));
    }

    @Test
    void testFilter() {
        assertEquals(2, service.filter(DAY1, null).size());
        assertEquals(2, service.filter(null, Category.FOOD).size());
        assertEquals(1, service.filter(DAY2, Category.FOOD).size());
        assertEquals(3, service.filter(null, null).size());
    }

    @Test
    void testTotals() {
        List<Expense> all = service.getAll();
        Map<Category, BigDecimal> sums = service.totalsByCategory(all);
        assertEquals(10, sums.size());
        assertEquals(new BigDecimal("400.50"), sums.get(Category.FOOD));
        assertEquals(new BigDecimal("0.00"), sums.get(Category.GIFTS));
        assertEquals(new BigDecimal("500.50"), service.total(all));
    }

    @Test
    void testPercent() {
        assertEquals(new BigDecimal("19.98"), service.percent(new BigDecimal("100"), new BigDecimal("500.50")));
        assertEquals(new BigDecimal("0.00"), service.percent(BigDecimal.TEN, BigDecimal.ZERO));
    }

    @Test
    void testSavedToFile() {
        ExpenseService other = new ExpenseService(new ExpenseStorage(tempDir.resolve("e.csv")));
        assertEquals(3, other.getAll().size());
    }

    @Test
    void testBrokenLinesInFile() throws IOException {
        Path file = tempDir.resolve("broken.csv");
        Files.writeString(file, String.join("\n",
                "мусор",
                "2026-11-01;FOOD;NaN",
                "2026-11-01;FOOD;-500",
                "2026-11-01;FOOD;0",
                "2026-11-01;FOOD;1000000000",
                "2026-11-01;NOPE;10",
                "2026-11-01;GIFTS;25.5"));
        ExpenseService other = new ExpenseService(new ExpenseStorage(file));
        assertEquals(1, other.getAll().size());
        assertEquals(Category.GIFTS, other.getAll().get(0).getCategory());
        assertEquals(new BigDecimal("25.50"), other.getAll().get(0).getAmount());
    }
}
