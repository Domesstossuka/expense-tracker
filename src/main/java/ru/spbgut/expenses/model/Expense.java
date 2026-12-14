package ru.spbgut.expenses.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Одна трата: когда, на что и сколько.
 */
public class Expense {

    /**
     * Верхняя граница суммы одной траты (саму границу включать нельзя).
     */
    public static final BigDecimal MAX_AMOUNT = new BigDecimal("1000000000");

    private final LocalDate date;
    private final Category category;
    private final BigDecimal amount;

    /**
     * Создаёт трату.
     *
     * @param date     когда потратили
     * @param category на что потратили
     * @param amount   сколько, в рублях
     */
    public Expense(LocalDate date, Category category, BigDecimal amount) {
        this.date = date;
        this.category = category;
        this.amount = amount;
    }

    /**
     * @return дата траты
     */
    public LocalDate getDate() {
        return date;
    }

    /**
     * @return категория траты
     */
    public Category getCategory() {
        return category;
    }

    /**
     * @return сумма траты
     */
    public BigDecimal getAmount() {
        return amount;
    }

    /**
     * Проверяет, что сумма подходит: больше нуля и меньше {@link #MAX_AMOUNT}.
     * Одна и та же проверка нужна и при вводе, и при чтении файла, поэтому она лежит здесь.
     *
     * @param amount сумма (уже округлённая до копеек)
     * @return true, если сумма допустима
     */
    public static boolean isValidAmount(BigDecimal amount) {
        return amount != null && amount.signum() > 0 && amount.compareTo(MAX_AMOUNT) < 0;
    }
}
