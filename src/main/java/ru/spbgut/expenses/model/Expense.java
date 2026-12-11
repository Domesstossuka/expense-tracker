package ru.spbgut.expenses.model;

import java.time.LocalDate;

/**
 * Одна трата: когда, на что и сколько.
 */
public class Expense {

    private final LocalDate date;
    private final Category category;
    private final double amount;

    /**
     * Создаёт трату.
     *
     * @param date     когда потратили
     * @param category на что потратили
     * @param amount   сколько, в рублях
     */
    public Expense(LocalDate date, Category category, double amount) {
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
    public double getAmount() {
        return amount;
    }
}
