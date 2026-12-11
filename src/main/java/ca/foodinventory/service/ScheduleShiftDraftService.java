package ca.foodinventory.service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;

/** Turns hourly headcounts into anonymous, reviewable service-time shifts. */
public class ScheduleShiftDraftService {
    public record Shift(LocalDate date, String department, String role, LocalTime start,
                        LocalTime serviceStart, LocalTime end) {
        public Shift(LocalDate date, String department, String role, LocalTime start, LocalTime end) {
            this(date, department, role, start, start, end);
        }
        public double hours() { return java.time.Duration.between(serviceStart, end).toMinutes() / 60.0; }
        public double paidHours() { return java.time.Duration.between(start, end).toMinutes() / 60.0; }
        public double prepHours() { return java.time.Duration.between(start, serviceStart).toMinutes() / 60.0; }
    }

    public List<Shift> shifts(List<ScheduleStaffingRecommendationService.HourPlan> plans) {
        List<Shift> result = new ArrayList<>();
        for (LocalDate date : plans.stream().map(ScheduleStaffingRecommendationService.HourPlan::date).distinct().toList()) {
            var day = plans.stream().filter(plan -> plan.date().equals(date)).toList();
            add(result, date, day, "BOH", "Cook", ScheduleStaffingRecommendationService.HourPlan::cooks);
            reservePizzaSalad(result, date, 11, 15);
            reservePizzaSalad(result, date, 15, day.getLast().hour().getHour() + 1);
            alignPizzaSaladWithManualPattern(result, date);
            reserveOpeningCook(result, date);
            add(result, date, day, "BOH", "Dishwasher", ScheduleStaffingRecommendationService.HourPlan::dishwasher);
            add(result, date, day, "FOH", "Server", ScheduleStaffingRecommendationService.HourPlan::servers);
            add(result, date, day, "FOH", "Bartender", ScheduleStaffingRecommendationService.HourPlan::bartender);
            add(result, date, day, "FOH", "Host", ScheduleStaffingRecommendationService.HourPlan::host);
        }
        return List.copyOf(result);
    }

    private void alignPizzaSaladWithManualPattern(List<Shift> shifts, LocalDate date) {
        int lunch = -1;
        int dinner = -1;
        for (int index = 0; index < shifts.size(); index++) {
            Shift shift = shifts.get(index);
            if (!date.equals(shift.date()) || !"Pizza Salad".equals(shift.role())) continue;
            if (shift.serviceStart().equals(LocalTime.of(11, 0))) lunch = index;
            if (shift.serviceStart().equals(LocalTime.of(15, 0))) dinner = index;
        }
        if (lunch < 0 || dinner < 0) return;
        Shift dinnerShift = shifts.get(dinner);
        shifts.set(lunch, new Shift(date, "BOH", "Pizza Salad", LocalTime.of(10, 30),
                LocalTime.of(11, 0), LocalTime.of(17, 0)));
        shifts.set(dinner, new Shift(date, "BOH", "Pizza Salad", LocalTime.of(17, 0),
                LocalTime.of(17, 0), dinnerShift.end()));
    }

    private void reserveOpeningCook(List<Shift> shifts, LocalDate date) {
        // Prefer a regular Cook slot so Pizza Salad qualification does not gate opening prep.
        for (String role : List.of("Cook", "Pizza Salad")) {
            for (int index = 0; index < shifts.size(); index++) {
                Shift shift = shifts.get(index);
                if (shift.date().equals(date) && role.equals(shift.role())
                        && shift.serviceStart().equals(LocalTime.of(11, 0))) {
                    shifts.set(index, new Shift(date, "BOH", role, LocalTime.of(9, 0),
                            shift.serviceStart(), shift.end()));
                    return;
                }
            }
        }
    }

    private void reservePizzaSalad(List<Shift> shifts, LocalDate date, int blockStart, int blockEnd) {
        for (int index = 0; index < shifts.size(); index++) {
            Shift shift = shifts.get(index);
            if (shift.date().equals(date) && "Cook".equals(shift.role())
                    && shift.start().equals(LocalTime.of(blockStart, 0))
                    && shift.end().equals(LocalTime.of(blockEnd, 0))) {
                shifts.set(index, new Shift(date, "BOH", "Pizza Salad", shift.start(), shift.end()));
                return;
            }
        }
    }

    private void add(List<Shift> result, LocalDate date,
                     List<ScheduleStaffingRecommendationService.HourPlan> day,
                     String department, String role,
                     ToIntFunction<ScheduleStaffingRecommendationService.HourPlan> count) {
        // Separate lunch and dinner prevents an 11-hour core shift; short peaks get at least 3 hours.
        addBlock(result, date, day, department, role, count, 11, 15, 3);
        int close = day.getLast().hour().getHour() + 1;
        addBlock(result, date, day, department, role, count, 15, close, 3);
    }

    private void addBlock(List<Shift> result, LocalDate date,
                          List<ScheduleStaffingRecommendationService.HourPlan> day,
                          String department, String role,
                          ToIntFunction<ScheduleStaffingRecommendationService.HourPlan> count,
                          int blockStart, int blockEnd, int minimumHours) {
        var block = day.stream().filter(plan -> plan.hour().getHour() >= blockStart
                && plan.hour().getHour() < blockEnd).toList();
        int maximum = block.stream().mapToInt(count).max().orElse(0);
        for (int slot = 1; slot <= maximum; slot++) {
            final int staffSlot = slot;
            var active = block.stream().filter(plan -> count.applyAsInt(plan) >= staffSlot).toList();
            if (active.isEmpty()) continue;
            int start = active.getFirst().hour().getHour();
            int end = active.getLast().hour().getHour() + 1;
            while (end - start < minimumHours && start > blockStart) start--;
            while (end - start < minimumHours && end < blockEnd) end++;
            result.add(new Shift(date, department, role, LocalTime.of(start, 0), LocalTime.of(end, 0)));
        }
    }
}
