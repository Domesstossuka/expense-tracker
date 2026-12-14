package ru.spbgut.expenses.export;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.WorkbookUtil;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import ru.spbgut.expenses.model.Expense;

import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Сохраняет траты в файл Excel через Apache POI.
 */
public class ExcelExporter {

    private static final Logger log = LogManager.getLogger(ExcelExporter.class);
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    /**
     * Делает файл .xlsx: сверху заголовки, дальше сами траты, а в конце строка "Итого".
     *
     * @param expenses  траты, которые надо записать
     * @param file      куда сохранить файл
     * @param sheetName как назвать лист
     * @throws IOException если файл не получилось записать
     */
    public void export(List<Expense> expenses, Path file, String sheetName) throws IOException {
        try (Workbook workbook = new XSSFWorkbook(); OutputStream out = Files.newOutputStream(file)) {
            Sheet sheet = workbook.createSheet(WorkbookUtil.createSafeSheetName(sheetName));
            CellStyle bold = createBoldStyle(workbook);
            writeHeader(sheet, bold);
            int next = writeRows(sheet, expenses);
            writeTotal(sheet, expenses, next, bold);
            // ширина столбцов задаётся в 1/256 символа
            sheet.setColumnWidth(0, 14 * 256);
            sheet.setColumnWidth(1, 22 * 256);
            sheet.setColumnWidth(2, 16 * 256);
            workbook.write(out);
        }
        log.info("В Excel записано трат: {}", expenses.size());
    }

    /**
     * Стиль для жирного шрифта.
     */
    private CellStyle createBoldStyle(Workbook workbook) {
        Font font = workbook.createFont();
        font.setBold(true);
        CellStyle style = workbook.createCellStyle();
        style.setFont(font);
        return style;
    }

    /**
     * Пишет первую строку с заголовками столбцов.
     */
    private void writeHeader(Sheet sheet, CellStyle style) {
        String[] titles = {"Дата", "Категория", "Сумма, руб."};
        Row row = sheet.createRow(0);
        for (int i = 0; i < titles.length; i++) {
            row.createCell(i).setCellValue(titles[i]);
            row.getCell(i).setCellStyle(style);
        }
    }

    /**
     * Пишет строки с тратами.
     *
     * @return номер следующей свободной строки
     */
    private int writeRows(Sheet sheet, List<Expense> expenses) {
        int index = 1;
        for (Expense e : expenses) {
            Row row = sheet.createRow(index++);
            row.createCell(0).setCellValue(e.getDate().format(DATE_FORMAT));
            row.createCell(1).setCellValue(e.getCategory().getTitle());
            row.createCell(2).setCellValue(e.getAmount().doubleValue());
        }
        return index;
    }

    /**
     * Пишет последнюю строку с итогом.
     */
    private void writeTotal(Sheet sheet, List<Expense> expenses, int rowIndex, CellStyle style) {
        // считаем итог для последней строки
        BigDecimal total = expenses.stream().map(Expense::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        Row row = sheet.createRow(rowIndex);
        row.createCell(1).setCellValue("Итого");
        row.getCell(1).setCellStyle(style);
        row.createCell(2).setCellValue(total.doubleValue());
        row.getCell(2).setCellStyle(style);
    }
}
