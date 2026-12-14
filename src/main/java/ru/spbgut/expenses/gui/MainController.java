package ru.spbgut.expenses.gui;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.chart.PieChart;
import javafx.scene.control.Alert;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.stage.FileChooser;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import ru.spbgut.expenses.export.ExcelExporter;
import ru.spbgut.expenses.model.Category;
import ru.spbgut.expenses.model.Expense;
import ru.spbgut.expenses.service.ExpenseService;
import ru.spbgut.expenses.storage.ExpenseStorage;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Контроллер главного окна. Здесь только то, что происходит по нажатию кнопок,
 * а как всё выглядит, написано в main.fxml и style.css.
 */
public class MainController {

    private static final Logger log = LogManager.getLogger(MainController.class);
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private final ExpenseService service = new ExpenseService(new ExpenseStorage(Path.of("data", "expenses.csv")));
    private final ExcelExporter exporter = new ExcelExporter();
    private Map<Category, BigDecimal> sums;
    private BigDecimal total = BigDecimal.ZERO;

    @FXML private TextField amountField;
    @FXML private ComboBox<Category> categoryBox;
    @FXML private DatePicker dateField;
    @FXML private DatePicker filterDate;
    @FXML private ComboBox<Category> filterCategory;
    @FXML private TableView<Expense> expenseTable;
    @FXML private TableColumn<Expense, String> dateColumn;
    @FXML private TableColumn<Expense, String> categoryColumn;
    @FXML private TableColumn<Expense, String> amountColumn;
    @FXML private Label totalLabel;
    @FXML private ComboBox<Category> statCategoryBox;
    @FXML private Label selectedStatLabel;
    @FXML private TableView<Category> statsTable;
    @FXML private TableColumn<Category, String> statCategoryColumn;
    @FXML private TableColumn<Category, String> statSumColumn;
    @FXML private TableColumn<Category, String> statPercentColumn;
    @FXML private PieChart pieChart;
    @FXML private Label statusLabel;

    /**
     * Срабатывает один раз при открытии окна: заполняет списки и таблицы.
     */
    @FXML
    private void initialize() {
        categoryBox.setItems(FXCollections.observableArrayList(Category.values()));
        categoryBox.getSelectionModel().selectFirst();
        filterCategory.setItems(FXCollections.observableArrayList(Category.values()));
        statCategoryBox.setItems(FXCollections.observableArrayList(Category.values()));
        statCategoryBox.getSelectionModel().selectFirst();
        statCategoryBox.setOnAction(e -> showSelectedCategory());
        dateField.setValue(LocalDate.now());
        setupColumns();
        refresh();
    }

    /**
     * Нажали "Добавить трату".
     */
    @FXML
    private void onAdd() {
        try {
            Expense e = service.add(amountField.getText(), categoryBox.getValue(), dateField.getValue());
            amountField.clear();
            statusLabel.setText("Добавлено: " + e.getCategory() + ", " + money(e.getAmount()));
            refresh();
        } catch (IllegalArgumentException e) {
            showAlert(Alert.AlertType.ERROR, e.getMessage());
        } catch (IOException e) {
            log.error("Ошибка записи", e);
            showAlert(Alert.AlertType.ERROR, "Не удалось сохранить трату в файл");
        }
    }

    /**
     * Поменяли дату или категорию в фильтре, просто обновляем список.
     */
    @FXML
    private void onFilterChanged() {
        refresh();
    }

    /**
     * Нажали "Сбросить", убираем оба фильтра.
     */
    @FXML
    private void onResetFilter() {
        filterDate.setValue(null);
        filterCategory.getSelectionModel().clearSelection();
        refresh();
    }

    /**
     * Кнопка "Все траты" в блоке экспорта.
     */
    @FXML
    private void onExportAll() {
        export(service.getAll(), "Все траты", "expenses_all.xlsx");
    }

    /**
     * Кнопка "Траты выбранной категории". Категорию берём из фильтра списка.
     */
    @FXML
    private void onExportCategory() {
        Category category = filterCategory.getValue();
        if (category == null) {
            showAlert(Alert.AlertType.WARNING, "Сначала выберите категорию в фильтре списка трат");
            return;
        }
        export(service.filter(null, category), category.getTitle(), "expenses_" + category.name().toLowerCase() + ".xlsx");
    }

    /**
     * Говорим таблицам, что показывать в каждом столбце.
     */
    private void setupColumns() {
        dateColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDate().format(DATE_FORMAT)));
        categoryColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCategory().getTitle()));
        amountColumn.setCellValueFactory(c -> new SimpleStringProperty(money(c.getValue().getAmount())));
        statCategoryColumn.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTitle()));
        statSumColumn.setCellValueFactory(c -> new SimpleStringProperty(money(sums.get(c.getValue()))));
        statPercentColumn.setCellValueFactory(c -> new SimpleStringProperty(
                String.format("%.2f %%", service.percent(sums.get(c.getValue()), total))));
    }

    /**
     * Обновляет таблицу, статистику и диаграмму.
     */
    private void refresh() {
        List<Expense> all = service.getAll();
        // статистику считаем по всем тратам, а не только по отфильтрованным
        sums = service.totalsByCategory(all);
        total = service.total(all);
        expenseTable.setItems(FXCollections.observableArrayList(
                service.filter(filterDate.getValue(), filterCategory.getValue())));
        totalLabel.setText("Всего потрачено: " + money(total));
        List<Category> sorted = new ArrayList<>(sums.keySet());
        // категории с большими тратами показываем сверху
        sorted.sort((a, b) -> sums.get(b).compareTo(sums.get(a)));
        statsTable.setItems(FXCollections.observableArrayList(sorted));
        fillPieChart(sorted);
        showSelectedCategory();
    }

    /**
     * Заполняет круговую диаграмму (категории без трат не показываем).
     *
     * @param categories категории в нужном порядке
     */
    private void fillPieChart(List<Category> categories) {
        pieChart.getData().clear();
        for (Category c : categories) {
            if (sums.get(c).signum() > 0) {
                pieChart.getData().add(new PieChart.Data(c.getTitle(), sums.get(c).doubleValue()));
            }
        }
    }

    /**
     * Показывает сумму и процент для категории, выбранной в списке справа.
     */
    private void showSelectedCategory() {
        Category c = statCategoryBox.getValue();
        if (c == null) {
            selectedStatLabel.setText("Выберите категорию");
            return;
        }
        selectedStatLabel.setText(c.getTitle() + ": " + money(sums.get(c))
                + " (" + String.format("%.2f", service.percent(sums.get(c), total)) + " % от всех трат)");
    }

    /**
     * Общая часть экспорта: спрашиваем, куда сохранить, и записываем файл.
     *
     * @param expenses  что экспортировать
     * @param sheetName название листа
     * @param fileName  имя файла по умолчанию
     */
    private void export(List<Expense> expenses, String sheetName, String fileName) {
        if (expenses.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Нет трат для экспорта");
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setInitialFileName(fileName);
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Excel (*.xlsx)", "*.xlsx"));
        File file = chooser.showSaveDialog(expenseTable.getScene().getWindow());
        if (file == null) {
            return;
        }
        // если имя ввели без .xlsx, дописываем сами
        Path path = file.toPath();
        if (!path.getFileName().toString().toLowerCase().endsWith(".xlsx")) {
            path = path.resolveSibling(path.getFileName() + ".xlsx");
        }
        try {
            exporter.export(expenses, path, sheetName);
            statusLabel.setText("Файл сохранён: " + path.toAbsolutePath());
        } catch (IOException e) {
            log.error("Ошибка экспорта", e);
            showAlert(Alert.AlertType.ERROR, "Не удалось сохранить файл Excel");
        }
    }

    /**
     * @param value сумма
     * @return сумма в виде строки с рублём
     */
    private String money(BigDecimal value) {
        return String.format("%.2f ₽", value);
    }

    /**
     * Показывает окно с сообщением.
     *
     * @param type тип окна (ошибка, предупреждение)
     * @param text текст сообщения
     */
    private void showAlert(Alert.AlertType type, String text) {
        Alert alert = new Alert(type, text);
        alert.setHeaderText(null);
        alert.showAndWait();
    }
}
