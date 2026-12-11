package ca.foodinventory.service;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScheduleShiftDraftServiceTest {
    @Test
    void coversHourlyDemandWithReviewableServiceShifts() {
        LocalDate friday = LocalDate.of(2026, 11, 20);
        var plans = java.util.stream.IntStream.range(11, 23).mapToObj(hour ->
                new ScheduleStaffingRecommendationService.HourPlan(friday, LocalTime.of(hour, 0),
                        0, 0, 0, 0, 0,
                        hour == 17 ? 5 : hour < 20 ? 3 : 1,
                        hour == 17 ? 5 : hour < 20 ? 3 : 1,
                        hour >= 15 ? 1 : 0, hour == 17 ? 1 : 0, hour == 17 ? 1 : 0,
                        4, 4)).toList();
        List<ScheduleShiftDraftService.Shift> shifts = new ScheduleShiftDraftService().shifts(plans);

        assertTrue(shifts.stream().allMatch(shift -> shift.hours() >= 3));
        assertEquals(23, shifts.stream().filter(shift -> shift.role().equals("Bartender"))
                .findFirst().orElseThrow().end().getHour());
        assertEquals(4.5, new ScheduleShiftDraftService.Shift(friday, "FOH", "Server",
                LocalTime.of(15, 30), LocalTime.of(20, 0)).hours());
        for (var plan : plans) {
            long cooks = shifts.stream().filter(shift -> (shift.role().equals("Cook")
                    || shift.role().equals("Pizza Salad"))
                    && !shift.serviceStart().isAfter(plan.hour()) && shift.end().isAfter(plan.hour())).count();
            assertTrue(cooks >= plan.cooks(), "Cook coverage at " + plan.hour());
            assertEquals(1, shifts.stream().filter(shift -> shift.role().equals("Pizza Salad")
                    && !shift.serviceStart().isAfter(plan.hour()) && shift.end().isAfter(plan.hour())).count(),
                    "Pizza Salad coverage at " + plan.hour());
        }
        assertEquals(2, shifts.stream().filter(shift -> shift.role().equals("Pizza Salad")).count());
        var pizzaLunch = shifts.stream().filter(shift -> shift.role().equals("Pizza Salad")
                && shift.serviceStart().equals(LocalTime.of(11, 0))).findFirst().orElseThrow();
        assertEquals(LocalTime.of(10, 30), pizzaLunch.start());
        assertEquals(LocalTime.of(17, 0), pizzaLunch.end());
        assertEquals(LocalTime.of(17, 0), shifts.stream().filter(shift -> shift.role().equals("Pizza Salad")
                && shift.serviceStart().equals(LocalTime.of(17, 0))).findFirst().orElseThrow().start());
        var opening = shifts.stream().filter(shift -> shift.start().equals(LocalTime.of(9, 0))).toList();
        assertEquals(1, opening.size());
        assertEquals("Cook", opening.getFirst().role());
        assertEquals(LocalTime.of(11, 0), opening.getFirst().serviceStart());
        assertEquals(2.0, opening.getFirst().prepHours());
        assertEquals(opening.getFirst().hours() + 2.0, opening.getFirst().paidHours());
    }
}
