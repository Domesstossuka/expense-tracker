package ru.spbgut.expenses;

import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.spbgut.expenses.export.ExcelExporter;
import ru.spbgut.expenses.model.Category;
import ru.spbgut.expenses.model.Expense;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Проверяем запись в Excel.
 */
class ExcelExporterTest {

    @TempDir
    Path tempDir;

    private final List<Expense> expenses = List.of(
            new Expense(LocalDate.of(2026, 11, 1), Category.FOOD, new BigDecimal("100.00")),
            new Expense(LocalDate.of(2026, 11, 2), Category.GIFTS, new BigDecimal("50.50")));

    @Test
    void testExport() throws Exception {
        Path file = tempDir.resolve("out.xlsx");
        new ExcelExporter().export(expenses, file, "Все траты");

        try (Workbook workbook = WorkbookFactory.create(file.toFile())) {
            Sheet sheet = workbook.getSheetAt(0);
            assertEquals("Дата", sheet.getRow(0).getCell(0).getStringCellValue());
            assertEquals("Еда", sheet.getRow(1).getCell(1).getStringCellValue());
            assertEquals(3, sheet.getLastRowNum());
            assertEquals(150.5, sheet.getRow(3).getCell(2).getNumericCellValue(), 0.001);
        }
    }

    @Test
    void testWrongFolder() {
        Path bad = tempDir.resolve("no_such_folder").resolve("out.xlsx");
        assertThrows(IOException.class, () -> new ExcelExporter().export(expenses, bad, "Лист"));
    }
}
