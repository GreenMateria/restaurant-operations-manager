package ca.foodinventory.service;

import ca.foodinventory.TestDatabaseSupport;
import ca.foodinventory.dao.AlcoholSalesMappingDao;
import ca.foodinventory.dao.NewPosMenuItemDao;
import ca.foodinventory.model.AlcoholSalesMapping;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AlcoholVarianceServiceTest {
    @TempDir
    Path tempDir;

    @Test
    void newPosMixedDrinkUsesEveryIngredientWithoutDuplicatingSales() throws Exception {
        TestDatabaseSupport.useTempSqliteDatabase(tempDir.resolve("new-pos-alcohol.db"));
        int template = TestDatabaseSupport.insertTemplate("Alcohol Count", "ALCOHOL");
        int opening = TestDatabaseSupport.insertCount(template, "2026-11-01", "2026-10-26", "2026-11-01");
        int closing = TestDatabaseSupport.insertCount(template, "2026-11-08", "2026-11-02", "2026-11-08");
        int wine = TestDatabaseSupport.insertProduct("WINE1", "House Wine", "WINE", "EACH",
                1, "1 bottle", new BigDecimal("20.00"));
        int liquor = TestDatabaseSupport.insertProduct("LIQUOR1", "House Liquor", "LIQUOR", "EACH",
                1, "1 bottle", new BigDecimal("30.00"));
        for (int product : new int[]{wine, liquor}) {
            TestDatabaseSupport.insertTemplateLine(template, product, product == wine ? "WINE" : "LIQUOR", product, null);
            TestDatabaseSupport.insertCountLine(opening, product, 10);
            TestDatabaseSupport.insertCountLine(closing, product, 9);
        }
        new NewPosMenuItemDao().addDiscoveredNames(List.of("Mixed Wine Cocktail"));
        new AlcoholSalesMappingDao().save(new AlcoholSalesMapping(0,
                NewPosAlcoholKey.of("Mixed Wine Cocktail"), "Mixed Wine Cocktail", "WINE", wine,
                "WINE1", "House Wine", 1, "EACH", true));
        new AlcoholSalesMappingDao().save(new AlcoholSalesMapping(0,
                NewPosAlcoholKey.of("Mixed Wine Cocktail"), "Mixed Wine Cocktail", "LIQUOR", liquor,
                "LIQUOR1", "House Liquor", 2, "EACH", true));
        Path report = tempDir.resolve("new-pos-usage.xlsx");
        try (var workbook = new XSSFWorkbook(); var output = Files.newOutputStream(report)) {
            var sheet = workbook.createSheet("Usage");
            var header = sheet.createRow(0);
            String[] headings = {"Name", "Monday", "Tuesday", "Wednesday", "Thursday",
                    "Friday", "Saturday", "Sunday", "Week to Date"};
            for (int column = 0; column < headings.length; column++)
                header.createCell(column).setCellValue(headings[column]);
            var item = sheet.createRow(1);
            item.createCell(0).setCellValue("Mixed Wine Cocktail");
            item.createCell(1).setCellValue(2);
            item.createCell(8).setCellValue(2);
            sheet.createRow(2).createCell(0).setCellValue("Dinner");
            var repeat = sheet.createRow(3);
            repeat.createCell(0).setCellValue("Mixed Wine Cocktail");
            repeat.createCell(1).setCellValue(2);
            repeat.createCell(8).setCellValue(2);
            sheet.createRow(4).createCell(0).setCellValue("Dinner");
            var footer = sheet.createRow(5);
            footer.createCell(0).setCellValue("Selected Week:");
            footer.createCell(1).setCellValue(DateUtil.getExcelDate(Date.from(
                    LocalDate.of(2026, 11, 2).atStartOfDay(ZoneId.systemDefault()).toInstant())));
            footer.createCell(3).setCellValue(DateUtil.getExcelDate(Date.from(
                    LocalDate.of(2026, 11, 8).atStartOfDay(ZoneId.systemDefault()).toInstant())));
            workbook.write(output);
        }
        assertTrue(NewPosWeekdayReportDetector.matches(report.toFile()));
        assertEquals(4.0, new NewPosUsagePreviewService().preview(report.toFile(),
                new NewPosMenuItemDao().findAll()).rows().getFirst().weekToDate());
        var service = new AlcoholVarianceService();
        var result = service.generate(opening, closing, "All Alcohol", report.toFile());
        assertEquals(2, result.rows().size());
        assertEquals(4.0, result.rows().stream().filter(row -> row.getCategory().equals("WINE"))
                .findFirst().orElseThrow().getSoldUsage());
        assertEquals(8.0, result.rows().stream().filter(row -> row.getCategory().equals("LIQUOR"))
                .findFirst().orElseThrow().getSoldUsage());
        assertEquals(1, service.generate(opening, closing, "WINE", report.toFile()).rows().size());
        assertEquals(1, service.generate(opening, closing, "LIQUOR", report.toFile()).rows().size());
    }

    @Test
    void microsPluUsesWineAndLiquorIngredientsFromOneSaleQuantity() throws Exception {
        TestDatabaseSupport.useTempSqliteDatabase(tempDir.resolve("micros-mixed-drink.db"));
        int template = TestDatabaseSupport.insertTemplate("Alcohol Count", "ALCOHOL");
        int opening = TestDatabaseSupport.insertCount(template, "2026-10-25", "2026-10-19", "2026-10-25");
        int closing = TestDatabaseSupport.insertCount(template, "2026-11-01", "2026-10-26", "2026-11-01");
        int wine = TestDatabaseSupport.insertProduct("MWINE", "Mixed Drink Wine", "WINE", "EACH",
                1, "1 bottle", new BigDecimal("20.00"));
        int liquor = TestDatabaseSupport.insertProduct("MLIQUOR", "Mixed Drink Liquor", "LIQUOR", "EACH",
                1, "1 bottle", new BigDecimal("30.00"));
        for (int product : new int[]{wine, liquor}) {
            TestDatabaseSupport.insertTemplateLine(template, product, product == wine ? "WINE" : "LIQUOR", product, null);
            TestDatabaseSupport.insertCountLine(opening, product, 10);
            TestDatabaseSupport.insertCountLine(closing, product, 9);
        }
        var mappings = new AlcoholSalesMappingDao();
        mappings.save(new AlcoholSalesMapping(0, "6530063", "Mixed Wine Cocktail", "WINE", wine,
                "MWINE", "Mixed Drink Wine", 1, "EACH", true));
        mappings.save(new AlcoholSalesMapping(0, "6530063", "Mixed Wine Cocktail", "LIQUOR", liquor,
                "MLIQUOR", "Mixed Drink Liquor", 2, "EACH", true));
        Path report = tempDir.resolve("micros-usage.xlsx");
        try (var workbook = new XSSFWorkbook(); var output = Files.newOutputStream(report)) {
            var row = workbook.createSheet("Sales Mix").createRow(0);
            row.createCell(0).setCellValue("Mixed Wine Cocktail");
            row.createCell(1).setCellValue(6530063);
            row.createCell(17).setCellValue(3);
            workbook.write(output);
        }
        var service = new AlcoholVarianceService();
        var result = service.generate(opening, closing, "All Alcohol", report.toFile());
        assertEquals(2, result.rows().size());
        assertEquals(3.0, result.rows().stream().filter(row -> row.getCategory().equals("WINE"))
                .findFirst().orElseThrow().getSoldUsage());
        assertEquals(6.0, result.rows().stream().filter(row -> row.getCategory().equals("LIQUOR"))
                .findFirst().orElseThrow().getSoldUsage());
    }

    @Test
    void keepsWineCategoryAndVarianceWhenMappedPluHasNoSales() throws Exception {
        TestDatabaseSupport.useTempSqliteDatabase(tempDir.resolve("wine-variance.db"));
        int template = TestDatabaseSupport.insertTemplate("Alcohol Count", "ALCOHOL");
        int opening = TestDatabaseSupport.insertCount(template, "2026-09-20", "2026-09-14", "2026-09-20");
        int closing = TestDatabaseSupport.insertCount(template, "2026-09-27", "2026-09-21", "2026-09-27");
        var mappings = new AlcoholSalesMappingDao();
        for (String section : new String[]{"RED", "WHITE"}) {
            int product = TestDatabaseSupport.insertProduct(section, section + " wine", "WINE", "EACH",
                    1, "1 bottle", new BigDecimal("20.00"));
            TestDatabaseSupport.insertTemplateLine(template, product, section, product, null);
            TestDatabaseSupport.insertCountLine(opening, product, 10);
            TestDatabaseSupport.insertCountLine(closing, product, 9);
            mappings.save(new AlcoholSalesMapping(0, "653" + product, section + " bottle", "WINE",
                    product, section, section + " wine", 1, "EACH", true));
        }
        Path report = tempDir.resolve("usage.xlsx");
        try (var workbook = new XSSFWorkbook(); var output = Files.newOutputStream(report)) {
            // Missing PLUs represent no recorded sales for these mapped bottles.
            workbook.createSheet("Sales Mix");
            workbook.write(output);
        }
        var service = new AlcoholVarianceService();
        for (String category : new String[]{"All Alcohol", "WINE"}) {
            var result = service.generate(opening, closing, category, report.toFile());
            assertEquals(2, result.rows().size());
            for (var row : result.rows()) {
                assertEquals("WINE", row.getCategory());
                assertEquals(0.0, row.getSoldUsage());
                assertEquals(1.0, row.getActualUsage());
                assertEquals(1.0, row.getVariance());
            }
        }
        assertEquals(0, service.generate(opening, closing, "BEER", report.toFile()).rows().size());
    }
}
