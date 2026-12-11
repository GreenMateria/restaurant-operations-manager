package ca.foodinventory.service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Draft demand calibrated from the supplied 69-day HOH and Stage Pulse exports. */
public class ScheduleStaffingRecommendationService {
    public record Rules(double recentVolumeWeight, double salesPatternWeight,
                        double hostDemandThreshold, double dishwasherDemandThreshold) {
        public Rules {
            if (recentVolumeWeight < 0 || recentVolumeWeight > 1
                    || salesPatternWeight < 0 || salesPatternWeight > 1 || hostDemandThreshold < 0
                    || dishwasherDemandThreshold < 0)
                throw new IllegalArgumentException("Volume and sales-pattern weights must be 0–1; role thresholds cannot be negative.");
        }
    }

    public record HourPlan(LocalDate date, LocalTime hour, double food, double alcohol,
                           double estimatedGuests, double bohDemand, double fohDemand,
                           int cooks, int servers, int bartender, int host, int dishwasher,
                           int baselineCooks, int baselineServers) {
        public double sales() { return food + alcohol; }
        public String period() {
            return hour.getHour() < 15 ? "Lunch" : hour.getHour() < 17 ? "Snack"
                    : hour.getHour() < 20 ? "Dinner" : "Late night";
        }
    }

    private record Coefficients(double bohBase, double bohPerGuest, double bohFloor,
                                double fohBase, double fohPerGuest, double fohFloor) { }
    private final Map<Integer, Coefficients> coefficients = loadCoefficients();
    private final Map<String, Double> historicalShares = loadShares();

    public List<HourPlan> recommend(List<ScheduleDraftPreviewService.Day> days,
                                    LocalDate targetMonday, Rules rules) {
        if (targetMonday.getDayOfWeek() != DayOfWeek.MONDAY)
            throw new IllegalArgumentException("Choose a Monday for the schedule week.");
        List<HourPlan> result = new ArrayList<>();
        for (var day : days) {
            LocalDate target = targetMonday.plusDays(day.date().getDayOfWeek().getValue() - 1);
            int close = target.getDayOfWeek() == DayOfWeek.FRIDAY || target.getDayOfWeek() == DayOfWeek.SATURDAY ? 23 : 22;
            for (int hour = 11; hour < close; hour++) {
                LocalTime time = LocalTime.of(hour, 0);
                double food = day.hourlyFoodSales().getOrDefault(time, 0.0);
                double alcohol = day.hourlyAlcoholSales().getOrDefault(time, 0.0);
                double guests = estimatedGuests(day, target.getDayOfWeek(), hour, close, rules);
                Coefficients c = coefficients.get(hour);
                double boh = Math.max(c.bohFloor(), quarter(c.bohBase() + c.bohPerGuest() * guests));
                double foh = Math.max(c.fohFloor(), quarter(c.fohBase() + c.fohPerGuest() * guests));
                boolean lunch = hour < 15;
                boolean dinner = hour >= 15 && hour < 20;
                int bartender = lunch ? 0 : 1;
                int host = hour >= 17 && hour < 20 && foh >= rules.hostDemandThreshold() ? 1 : 0;
                boolean usualDishwasherDay = target.getDayOfWeek() == DayOfWeek.TUESDAY
                        || target.getDayOfWeek() == DayOfWeek.FRIDAY
                        || target.getDayOfWeek() == DayOfWeek.SATURDAY
                        || target.getDayOfWeek() == DayOfWeek.SUNDAY;
                int dishwasher = hour >= 17 && hour < 20 && boh >= rules.dishwasherDemandThreshold()
                        * (usualDishwasherDay ? 1 : 1.5) ? 1 : 0;
                int cooks = clamp((int) Math.ceil(boh - dishwasher), lunch || dinner ? 2 : 1, 8);
                int servers = clamp((int) Math.ceil(foh - bartender - host), lunch || dinner ? 2 : 1, 10);
                result.add(new HourPlan(target, time, food, alcohol, guests, boh, foh,
                        cooks, servers, bartender, host, dishwasher,
                        lunch ? 2 : dinner ? 4 : 1, lunch ? 3 : dinner ? 4 : 1));
            }
        }
        return List.copyOf(result);
    }

    private double estimatedGuests(ScheduleDraftPreviewService.Day day, DayOfWeek weekday,
                                   int hour, int close, Rules rules) {
        double historicalTotal = 0, salesTotal = 0;
        for (int candidate = 11; candidate < close; candidate++) {
            historicalTotal += historicalShares.getOrDefault(shareKey(weekday, candidate), 0.0);
            salesTotal += positiveSales(day, candidate);
        }
        double projectedDailyGuests = rules.recentVolumeWeight() * Math.max(0, day.guests())
                + (1 - rules.recentVolumeWeight()) * historicalTotal;
        double historyShare = historicalTotal == 0 ? 1.0 / (close - 11)
                : historicalShares.getOrDefault(shareKey(weekday, hour), 0.0) / historicalTotal;
        double salesShare = salesTotal == 0 ? historyShare : positiveSales(day, hour) / salesTotal;
        return projectedDailyGuests * ((1 - rules.salesPatternWeight()) * historyShare
                + rules.salesPatternWeight() * salesShare);
    }

    private double positiveSales(ScheduleDraftPreviewService.Day day, int hour) {
        return Math.max(0, day.hourlySales().getOrDefault(LocalTime.of(hour, 0), 0.0));
    }

    private String shareKey(DayOfWeek weekday, int hour) { return weekday.getValue() + ":" + hour; }
    private double quarter(double value) { return Math.round(value * 4.0) / 4.0; }
    private int clamp(int value, int minimum, int maximum) { return Math.max(minimum, Math.min(maximum, value)); }

    private Map<Integer, Coefficients> loadCoefficients() {
        try (var reader = resource("/schedule/pulse_demand_coefficients.csv")) {
            var values = new HashMap<Integer, Coefficients>();
            reader.readLine();
            String line;
            while ((line = reader.readLine()) != null) {
                String[] x = line.split(",");
                values.put(Integer.parseInt(x[0]), new Coefficients(Double.parseDouble(x[1]),
                        Double.parseDouble(x[2]), Double.parseDouble(x[3]), Double.parseDouble(x[4]),
                        Double.parseDouble(x[5]), Double.parseDouble(x[6])));
            }
            return Map.copyOf(values);
        } catch (IOException e) { throw new IllegalStateException("Could not load the Pulse demand model.", e); }
    }

    private Map<String, Double> loadShares() {
        try (var reader = resource("/schedule/pulse_hourly_profile.csv")) {
            var values = new HashMap<String, Double>();
            reader.readLine();
            String line;
            while ((line = reader.readLine()) != null) {
                String[] x = line.split(",");
                values.put(x[0] + ":" + x[1], Double.parseDouble(x[2]));
            }
            return Map.copyOf(values);
        } catch (IOException e) { throw new IllegalStateException("Could not load the Pulse hourly profile.", e); }
    }

    private BufferedReader resource(String path) {
        var stream = getClass().getResourceAsStream(path);
        if (stream == null) throw new IllegalStateException("Missing schedule model resource: " + path);
        return new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
    }
}
