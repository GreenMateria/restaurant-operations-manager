package ca.foodinventory.service;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;

import java.io.File;
import java.io.IOException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Read-only preview for the two weekly POS reports used by the schedule draft. */
public class ScheduleDraftPreviewService {
    public record Day(LocalDate date, double checks, double guests, double foodSales,
                      double alcoholSales, Map<String, Double> checksByPart,
                      Map<String, Double> guestsByPart,
                      Map<LocalTime, Double> hourlySales,
                      Map<LocalTime, Double> hourlyFoodSales,
                      Map<LocalTime, Double> hourlyAlcoholSales) {
        public double netSales() { return foodSales + alcoholSales; }
        public LocalTime busiestHour() {
            return hourlySales.entrySet().stream().max(Map.Entry.comparingByValue())
                    .map(Map.Entry::getKey).orElse(null);
        }
    }

    public record Preview(LocalDate start, LocalDate end, String location, List<Day> days) {
        public double weeklySales() { return days.stream().mapToDouble(Day::netSales).sum(); }
        public double weeklyChecks() { return days.stream().mapToDouble(Day::checks).sum(); }
        public double weeklyGuests() { return days.stream().mapToDouble(Day::guests).sum(); }
    }

    private record ServiceData(LocalDate start, LocalDate end, String location,
                               Map<LocalDate, Double> checks, Map<LocalDate, Double> guests,
                               Map<LocalDate, Double> spendPerCheck,
                               Map<LocalDate, Map<String, Double>> parts,
                               Map<LocalDate, Map<String, Double>> guestParts) { }
    private record HourlyData(LocalDate start, LocalDate end, String location,
                              Map<LocalDate, Double> food, Map<LocalDate, Double> alcohol,
                              Map<LocalDate, Map<LocalTime, Double>> hours,
                              Map<LocalDate, Map<LocalTime, Double>> foodHours,
                              Map<LocalDate, Map<LocalTime, Double>> alcoholHours) { }

    public Preview preview(File serviceFile, File hourlyFile) {
        ServiceData service = readService(serviceFile);
        HourlyData hourly = readHourly(hourlyFile);
        if (!service.start.equals(hourly.start) || !service.end.equals(hourly.end))
            throw new IllegalArgumentException("The reports cover different dates. Export both for the same completed week.");
        if (!service.location.equalsIgnoreCase(hourly.location))
            throw new IllegalArgumentException("The reports are for different locations.");
        if (service.start.getDayOfWeek() != DayOfWeek.MONDAY || service.end.getDayOfWeek() != DayOfWeek.SUNDAY
                || !service.start.plusDays(6).equals(service.end))
            throw new IllegalArgumentException("Choose a completed Monday-to-Sunday week for the draft schedule.");
        List<Day> days = new ArrayList<>();
        for (LocalDate date = service.start; !date.isAfter(service.end); date = date.plusDays(1)) {
            double checks = required(service.checks, date, "checks");
            double guests = required(service.guests, date, "guests");
            double food = required(hourly.food, date, "food sales");
            double alcohol = required(hourly.alcohol, date, "alcohol sales");
            double estimated = checks * required(service.spendPerCheck, date, "average spend");
            if (Math.abs(estimated - food - alcohol) > 0.10)
                throw new IllegalArgumentException("Sales do not reconcile on " + date
                        + ". Check the report filters and date range.");
            days.add(new Day(date, checks, guests, food, alcohol,
                    Map.copyOf(service.parts.getOrDefault(date, Map.of())),
                    Map.copyOf(service.guestParts.getOrDefault(date, Map.of())),
                    Map.copyOf(hourly.hours.getOrDefault(date, Map.of())),
                    Map.copyOf(hourly.foodHours.getOrDefault(date, Map.of())),
                    Map.copyOf(hourly.alcoholHours.getOrDefault(date, Map.of()))));
        }
        return new Preview(service.start, service.end, service.location, List.copyOf(days));
    }

    private ServiceData readService(File file) {
        try (Workbook book = WorkbookFactory.create(file)) {
            Sheet sheet = book.getSheetAt(0);
            Row range = sheet.getRow(8);
            LocalDate start = excelDate(range.getCell(1));
            LocalDate end = excelDate(range.getCell(3));
            String location = value(sheet.getRow(3).getCell(1));
            int header = -1;
            for (int row = 0; row < sheet.getLastRowNum(); row++) {
                if ("Name".equalsIgnoreCase(value(sheet.getRow(row) == null ? null : sheet.getRow(row).getCell(0)))
                        && "Check Count".equalsIgnoreCase(value(sheet.getRow(row + 1).getCell(0)))) {
                    header = row;
                    break;
                }
            }
            if (header < 0) throw new IllegalArgumentException("Service report is missing its Check Count table.");
            Map<LocalDate, Double> checks = new LinkedHashMap<>();
            Map<LocalDate, Double> guests = new LinkedHashMap<>();
            Map<LocalDate, Double> spend = new LinkedHashMap<>();
            Map<LocalDate, Map<String, Double>> parts = new LinkedHashMap<>();
            Map<LocalDate, Map<String, Double>> guestParts = new LinkedHashMap<>();
            int checkRow = header + 1;
            int guestRow = findRow(sheet, "Guest Count");
            int turnsRow = findRow(sheet, "Table Turns");
            int spendRow = findRow(sheet, "Average Spend per Check");
            if (guestRow < 0 || turnsRow < 0 || spendRow < 0)
                throw new IllegalArgumentException("Service report is missing guest or spend data.");
            for (int col = 1; col <= 7; col++) {
                LocalDate date = weekdayDate(start, end, value(sheet.getRow(header).getCell(col)));
                checks.put(date, number(sheet.getRow(checkRow).getCell(col)));
                guests.put(date, number(sheet.getRow(guestRow).getCell(col)));
                spend.put(date, number(sheet.getRow(spendRow).getCell(col)));
                Map<String, Double> byPart = new LinkedHashMap<>();
                for (int row = checkRow + 1; row < guestRow; row++) {
                    String part = value(sheet.getRow(row).getCell(0));
                    if (!part.isBlank()) byPart.put(part, number(sheet.getRow(row).getCell(col)));
                }
                parts.put(date, byPart);
                Map<String, Double> guestsForPart = new LinkedHashMap<>();
                for (int row = guestRow + 1; row < turnsRow; row++) {
                    String part = value(sheet.getRow(row).getCell(0));
                    if (!part.isBlank()) guestsForPart.put(part, number(sheet.getRow(row).getCell(col)));
                }
                guestParts.put(date, guestsForPart);
            }
            return new ServiceData(start, end, location, checks, guests, spend, parts, guestParts);
        } catch (IOException e) {
            throw new IllegalArgumentException("Could not read the Service by Weekday workbook.", e);
        }
    }

    private HourlyData readHourly(File file) {
        try (Workbook book = WorkbookFactory.create(file)) {
            Sheet sheet = book.getSheetAt(0);
            String[] dates = value(sheet.getRow(2).getCell(1)).split("\\s+-\\s+");
            if (dates.length != 2) throw new IllegalArgumentException("Hourly report has no date range.");
            DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/uuuu");
            LocalDate start = LocalDate.parse(dates[0].trim(), dateFormat);
            LocalDate end = LocalDate.parse(dates[1].trim(), dateFormat);
            String location = value(sheet.getRow(3).getCell(1));
            Row headings = sheet.getRow(7);
            Row totals = sheet.getRow(8);
            Map<LocalDate, Double> food = new LinkedHashMap<>();
            Map<LocalDate, Double> alcohol = new LinkedHashMap<>();
            Map<LocalDate, Map<LocalTime, Double>> hours = new LinkedHashMap<>();
            Map<LocalDate, Map<LocalTime, Double>> foodHours = new LinkedHashMap<>();
            Map<LocalDate, Map<LocalTime, Double>> alcoholHours = new LinkedHashMap<>();
            for (int col = 1; col < headings.getLastCellNum(); col++) {
                String[] heading = value(headings.getCell(col)).split("\\s+-\\s+");
                if (heading.length != 2) continue;
                LocalDate date = weekdayDate(start, end, heading[0]);
                String kind = heading[1].trim().toLowerCase(Locale.ROOT);
                if (kind.equals("food")) food.put(date, number(totals.getCell(col)));
                else if (kind.equals("alc")) alcohol.put(date, number(totals.getCell(col)));
                else continue;
                Map<LocalTime, Double> dayHours = hours.computeIfAbsent(date, key -> new LinkedHashMap<>());
                Map<LocalTime, Double> categoryHours = (kind.equals("food") ? foodHours : alcoholHours)
                        .computeIfAbsent(date, key -> new LinkedHashMap<>());
                for (int row = 9; row <= sheet.getLastRowNum(); row++) {
                    Row line = sheet.getRow(row);
                    if (line == null) continue;
                    String label = value(line.getCell(0));
                    if (label.isBlank()) continue;
                    LocalTime hour;
                    try { hour = LocalTime.parse(label.toUpperCase(Locale.ROOT), DateTimeFormatter.ofPattern("h:mm a", Locale.ROOT)); }
                    catch (RuntimeException ignored) { continue; }
                    double sales = number(line.getCell(col));
                    dayHours.merge(hour, sales, Double::sum);
                    categoryHours.merge(hour, sales, Double::sum);
                }
            }
            return new HourlyData(start, end, location, food, alcohol, hours, foodHours, alcoholHours);
        } catch (IOException e) {
            throw new IllegalArgumentException("Could not read the Hourly Sales workbook.", e);
        }
    }

    private int findRow(Sheet sheet, String label) {
        for (int row = 0; row <= sheet.getLastRowNum(); row++)
            if (sheet.getRow(row) != null && label.equalsIgnoreCase(value(sheet.getRow(row).getCell(0)))) return row;
        return -1;
    }

    private LocalDate weekdayDate(LocalDate start, LocalDate end, String text) {
        String shortDay = text.trim().substring(0, Math.min(3, text.trim().length())).toLowerCase(Locale.ROOT);
        for (LocalDate date = start; !date.isAfter(end); date = date.plusDays(1))
            if (date.getDayOfWeek().name().substring(0, 3).toLowerCase(Locale.ROOT).equals(shortDay)) return date;
        throw new IllegalArgumentException("Weekday column " + text + " is outside the report date range.");
    }

    private LocalDate excelDate(Cell cell) {
        if (cell == null || !DateUtil.isValidExcelDate(cell.getNumericCellValue()))
            throw new IllegalArgumentException("Service report has no selected-week dates.");
        return DateUtil.getLocalDateTime(cell.getNumericCellValue()).toLocalDate();
    }

    private double required(Map<LocalDate, Double> values, LocalDate date, String label) {
        Double value = values.get(date);
        if (value == null) throw new IllegalArgumentException("Missing " + label + " for " + date + ".");
        return value;
    }

    private double number(Cell cell) {
        if (cell == null) return 0;
        return cell.getCellType() == org.apache.poi.ss.usermodel.CellType.NUMERIC
                ? cell.getNumericCellValue() : Double.parseDouble(value(cell));
    }

    private String value(Cell cell) {
        return cell == null ? "" : new org.apache.poi.ss.usermodel.DataFormatter(Locale.CANADA).formatCellValue(cell).trim();
    }
}
