package ca.foodinventory.service;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ScheduleStaffingRecommendationServiceTest {
    private final ScheduleStaffingRecommendationService service = new ScheduleStaffingRecommendationService();

    @Test
    void distributesImportedDaypartGuestsAndProducesDifferentBusyHourCoverage() {
        var day = new ScheduleDraftPreviewService.Day(LocalDate.of(2026, 11, 13),
                100, 240, 0, 0, Map.of(),
                Map.of("Lunch", 60.0, "Snack", 40.0, "Dinner", 120.0, "Late Night", 20.0),
                Map.of(LocalTime.of(17, 0), 3_420.0),
                Map.of(LocalTime.of(17, 0), 2_950.0),
                Map.of(LocalTime.of(17, 0), 470.0));
        var monday = LocalDate.of(2026, 11, 16);
        var rows = service.recommend(List.of(day), monday,
                new ScheduleStaffingRecommendationService.Rules(1, .25, 4.5, 3));
        var lunch = rows.stream().filter(r -> r.hour().equals(LocalTime.of(11, 0))).findFirst().orElseThrow();
        var peak = rows.stream().filter(r -> r.hour().equals(LocalTime.of(17, 0))).findFirst().orElseThrow();
        var late = rows.stream().filter(r -> r.hour().equals(LocalTime.of(22, 0))).findFirst().orElseThrow();

        assertEquals(12, rows.size());
        assertEquals(240, rows.stream().mapToDouble(ScheduleStaffingRecommendationService.HourPlan::estimatedGuests).sum(), .01);
        assertTrue(peak.bohDemand() > lunch.bohDemand());
        assertTrue(peak.fohDemand() > lunch.fohDemand());
        assertTrue(peak.cooks() > lunch.cooks());
        assertEquals(1, peak.host());
        assertEquals(1, peak.dishwasher());
        assertEquals(1, late.bartender());

        var salesLed = service.recommend(List.of(day), monday,
                new ScheduleStaffingRecommendationService.Rules(1, 1, 4.5, 3));
        assertTrue(salesLed.stream().filter(r -> r.hour().equals(LocalTime.of(17, 0)))
                .findFirst().orElseThrow().estimatedGuests() > peak.estimatedGuests());
    }
}
