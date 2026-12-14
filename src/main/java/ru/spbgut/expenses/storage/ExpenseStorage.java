package ru.spbgut.expenses.storage;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.spbgut.expenses.model.Category;
import ru.spbgut.expenses.model.Expense;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Работает с файлом, где лежат траты. Одна строка = одна трата,
 * формат такой: дата;КАТЕГОРИЯ;сумма.
 */
public class ExpenseStorage {

    private static final Logger log = LogManager.getLogger(ExpenseStorage.class);

    private final Path file;

    /**
     * Создаёт хранилище.
     *
     * @param file путь к файлу с тратами
     */
    public ExpenseStorage(Path file) {
        this.file = file;
    }

    /**
     * Читает все траты из файла. Если файла ещё нет, вернёт пустой список,
     * а плохие строки просто пропускаются.
     *
     * @return список трат
     * @throws IOException если файл не получилось прочитать
     */
    public List<Expense> load() throws IOException {
        List<Expense> result = new ArrayList<>();
        // нет файла - значит трат ещё не было
        if (!Files.exists(file)) {
            return result;
        }
        for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            Expense expense = parseLine(line);
            if (expense != null) {
                result.add(expense);
            }
        }
        log.info("Загружено трат: {}", result.size());
        return result;
    }

    /**
     * Дописывает трату в конец файла.
     *
     * @param expense трата
     * @throws IOException если записать не удалось
     */
    public void save(Expense expense) throws IOException {
        Path folder = file.toAbsolutePath().getParent();
        if (folder != null) {
            Files.createDirectories(folder);
        }
        String line = expense.getDate() + ";" + expense.getCategory().name() + ";" + expense.getAmount().toPlainString();
        Files.writeString(file, line + System.lineSeparator(), StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    /**
     * Разбирает одну строку файла.
     *
     * @param line строка вида дата;КАТЕГОРИЯ;сумма
     * @return трата или null, если строка плохая
     */
    private Expense parseLine(String line) {
        try {
            // строка выглядит так: 2026-12-01;FOOD;350.00
            String[] parts = line.split(";");
            // сумму округляем так же, как при вводе, и проверяем той же проверкой
            BigDecimal amount = new BigDecimal(parts[2].trim()).setScale(2, RoundingMode.HALF_UP);
            // в файл могли руками дописать что угодно, поэтому сумму тоже проверяем
            if (!Expense.isValidAmount(amount)) {
                log.warn("Пропущена трата с неправильной суммой: {}", line);
                return null;
            }
            return new Expense(LocalDate.parse(parts[0]), Category.valueOf(parts[1]), amount);
        } catch (RuntimeException e) {
            log.warn("Пропущена плохая строка: {}", line);
            return null;
        }
    }
}
