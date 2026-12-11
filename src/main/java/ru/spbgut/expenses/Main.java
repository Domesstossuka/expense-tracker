package ru.spbgut.expenses;

import javafx.application.Application;
import ru.spbgut.expenses.gui.MainApp;

/**
 * Отсюда запускается вся программа. Отдельный класс нужен потому, что jar с JavaFX
 * иначе не стартует из консоли.
 */
public class Main {

    /**
     * Запуск приложения.
     *
     * @param args аргументы командной строки, мы их не используем
     */
    public static void main(String[] args) {
        Application.launch(MainApp.class, args);
    }
}
