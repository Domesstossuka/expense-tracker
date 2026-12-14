package ru.spbgut.expenses.service;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.spbgut.expenses.model.Category;
import ru.spbgut.expenses.model.Expense;
import ru.spbgut.expenses.storage.ExpenseStorage;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Главный класс с логикой: добавляем траты, фильтруем их и считаем статистику.
 * Деньги считаем в BigDecimal, чтобы не копились ошибки округления.
 */
public class ExpenseService {

    private static final Logger log = LogManager.getLogger(ExpenseService.class);
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private final ExpenseStorage storage;
    private final List<Expense> expenses = new ArrayList<>();

    /**
     * При создании сразу подгружаем сохранённые траты из файла.
     *
     * @param storage откуда брать и куда сохранять траты
     */
    public ExpenseService(ExpenseStorage storage) {
        this.storage = storage;
        try {
            expenses.addAll(storage.load());
        } catch (IOException e) {
            log.error("Не удалось прочитать файл с тратами", e);
        }
    }

    /**
     * Превращает то, что ввели в поле, в сумму. Подходит и точка, и запятая.
     *
     * @param text что ввёл пользователь
     * @return сумма, округлённая до копеек
     * @throws IllegalArgumentException если ввели что-то не то
     */
    public static BigDecimal parseAmount(String text) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Введите сумму");
        }
        // запятую меняем на точку, пробелы убираем
        String s = text.trim().replace(" ", "").replace(',', '.');
        // только цифры и одна точка, иначе пропустится всякое вроде 5d или 0x10
        if (!s.matches("-?\\d+(\\.\\d+)?")) {
            throw new IllegalArgumentException("Сумма должна быть числом");
        }
        // сначала округляем до копеек, и только потом проверяем границы:
        // так 0.0001 превратится в 0.00 и будет отклонена, а 999999999.999 станет 1000000000.00
        // и тоже будет отклонена (раньше такая трата сохранялась, а после перезапуска пропадала)
        BigDecimal amount = new BigDecimal(s).setScale(2, RoundingMode.HALF_UP);
        if (amount.signum() <= 0) {
            throw new IllegalArgumentException("Сумма должна быть больше нуля");
        }
        if (!Expense.isValidAmount(amount)) {
            throw new IllegalArgumentException("Слишком большая сумма");
        }
        return amount;
    }

    /**
     * Проверяет данные, сохраняет трату в файл и добавляет её в список.
     *
     * @param amountText сумма (как её ввёл пользователь)
     * @param category   категория
     * @param date       дата
     * @return добавленная трата
     * @throws IllegalArgumentException если данные неправильные
     * @throws IOException              если не получилось записать в файл
     */
    public Expense add(String amountText, Category category, LocalDate date) throws IOException {
        if (category == null) {
            throw new IllegalArgumentException("Выберите категорию");
        }
        if (date == null) {
            throw new IllegalArgumentException("Выберите дату");
        }
        // сначала проверяем сумму, и только потом пишем в файл
        Expense expense = new Expense(date, category, parseAmount(amountText));
        storage.save(expense);
        expenses.add(expense);
        log.info("Добавлена трата: {} {} {}", date, category, expense.getAmount());
        return expense;
    }

    /**
     * Отдаёт все траты. Возвращаем копию, чтобы список снаружи случайно не изменили.
     *
     * @return копия списка со всеми тратами
     */
    public List<Expense> getAll() {
        return new ArrayList<>(expenses);
    }

    /**
     * Отбирает траты за день и/или по категории. Если передали null,
     * то этот фильтр просто пропускаем. Новые траты идут первыми.
     *
     * @param date     дата или null
     * @param category категория или null
     * @return подходящие траты
     */
    public List<Expense> filter(LocalDate date, Category category) {
        return expenses.stream()
                .filter(e -> date == null || e.getDate().equals(date))
                .filter(e -> category == null || e.getCategory() == category)
                .sorted(Comparator.comparing(Expense::getDate).reversed())
                .collect(Collectors.toList());
    }

    /**
     * Считает, сколько всего потрачено.
     *
     * @param list список трат
     * @return общая сумма (с двумя знаками после запятой)
     */
    public BigDecimal total(List<Expense> list) {
        return list.stream()
                .map(Expense::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Считает сумму по каждой категории. Если трат в категории нет, будет 0.00.
     *
     * @param list список трат
     * @return сумма для каждой категории
     */
    public Map<Category, BigDecimal> totalsByCategory(List<Expense> list) {
        Map<Category, BigDecimal> result = new HashMap<>();
        for (Category c : Category.values()) {
            BigDecimal sum = list.stream()
                    .filter(e -> e.getCategory() == c)
                    .map(Expense::getAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            result.put(c, sum.setScale(2, RoundingMode.HALF_UP));
        }
        return result;
    }

    /**
     * Считает, сколько процентов часть составляет от всей суммы.
     *
     * @param part  часть
     * @param total вся сумма
     * @return процент с двумя знаками (если вся сумма равна 0, то 0.00)
     */
    public BigDecimal percent(BigDecimal part, BigDecimal total) {
        // чтобы не делить на ноль
        if (total.signum() == 0) {
            return BigDecimal.ZERO.setScale(2);
        }
        return part.multiply(HUNDRED).divide(total, 2, RoundingMode.HALF_UP);
    }
}
