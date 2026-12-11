package ru.spbgut.expenses.gui;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Запускает окно: берёт разметку из main.fxml и подключает style.css.
 */
public class MainApp extends Application {

    private static final Logger log = LogManager.getLogger(MainApp.class);

    /**
     * Открывает главное окно.
     *
     * @param stage окно программы
     * @throws Exception если main.fxml не загрузился
     */
    @Override
    public void start(Stage stage) throws Exception {
        Parent root = FXMLLoader.load(getClass().getResource("main.fxml"));
        Scene scene = new Scene(root, 1150, 700);
        scene.getStylesheets().add(getClass().getResource("style.css").toExternalForm());
        stage.setTitle("Учёт личных трат");
        stage.setScene(scene);
        stage.show();
        log.info("Приложение запущено");
    }
}
