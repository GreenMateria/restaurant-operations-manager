package ca.foodinventory.service;

import ca.foodinventory.model.LabourEmployee;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ScheduleEmployeeAssignmentServiceTest {
    private final ScheduleEmployeeAssignmentService service = new ScheduleEmployeeAssignmentService();

    @Test
    void assignsAvailableBohOpenersClosersAndEveningStaff() {
        LocalDate monday = LocalDate.of(2026, 11, 23);
        var shifts = List.of(
                shift(monday, "Cook", 11, 15),
                shift(monday, "Cook", 15, 22),
                shift(monday, "Dishwasher", 17, 20),
                new ScheduleShiftDraftService.Shift(monday, "FOH", "Server", LocalTime.of(17, 0), LocalTime.of(20, 0)));
        var opener = employee(1, "Alice", "Cook", "A??????", true, false);
        opener.setPositionName("Line Chef");
        var closer = employee(2, "Bob", "Cook", "A??????", false, true);
        var dishwasher = employee(3, "Dan", "Dishwasher", "E??????", false, false);
        dishwasher.setEveningStart("16:00");

        var result = service.assignBoh(shifts, List.of(opener, closer, dishwasher), positions());
        assertEquals("Alice", result.get(0).employee().getName());
        assertEquals("Bob", result.get(1).employee().getName());
        assertEquals("Dan", result.get(2).employee().getName());
        assertFalse(result.get(3).filled());
        assertEquals("FOH setup pending", result.get(3).issue());
    }

    @Test
    void leavesUnknownAvailabilityAndMissingCloserVisible() {
        LocalDate monday = LocalDate.of(2026, 11, 23);
        var shifts = List.of(shift(monday, "Cook", 11, 15), shift(monday, "Cook", 15, 22));
        var opener = employee(1, "Alice", "Cook", "A??????", true, false);
        var unknown = employee(2, "Bob", "Cook", "???????", false, true);
        var result = service.assignBoh(shifts, List.of(opener, unknown), positions());
        assertEquals("Alice", result.get(0).employee().getName());
        assertFalse(result.get(1).filled());
        assertEquals("Needs an experienced closer", result.get(1).issue());
        assertEquals("Role or availability does not match",
                service.replacementIssue(result.get(1), unknown, result, positions()));
        assertEquals("Employee is not an experienced closer",
                service.replacementIssue(result.get(1), opener, result, positions()));
    }

    @Test
    void capsOneShiftPerDayAndFortyHoursPerWeek() {
        LocalDate monday = LocalDate.of(2026, 11, 23);
        var cook = employee(1, "Alex", "Cook", "AAAAAAA", true, true);
        var shifts = java.util.stream.IntStream.range(0, 6)
                .mapToObj(day -> shift(monday.plusDays(day), "Cook", 11, 19)).toList();
        var result = service.assignBoh(shifts, List.of(cook), positions());
        assertEquals(5, result.stream().filter(ScheduleEmployeeAssignmentService.Assignment::filled).count());
        assertEquals("Split-shift, 40-hour, or rest limit", result.getLast().issue());
    }

    @Test
    void eveningStartAndPositionMappingBlockUnsafeAssignments() {
        LocalDate monday = LocalDate.of(2026, 11, 23);
        var morning = shift(monday, "Cook", 11, 15);
        var evening = employee(1, "Alex", "Cook", "E??????", true, true);
        evening.setEveningStart("16:00");
        assertEquals("Choose a Labour Setup position for this role",
                service.assignBoh(List.of(morning), List.of(evening), Map.of()).getFirst().issue());
        assertEquals("No employee available at this time",
                service.assignBoh(List.of(morning), List.of(evening), positions()).getFirst().issue());
    }

    @Test
    void secondaryPositionAndSplitFlagAllowTwoBackToBackBohShifts() {
        LocalDate monday = LocalDate.of(2026, 11, 23);
        var cook = employee(1, "Alex", "Cook", "A??????", true, true);
        cook.setSecondaryPositionId(2);
        cook.setSplitShiftEligible(true);
        var shifts = List.of(shift(monday, "Cook", 11, 15),
                shift(monday, "Dishwasher", 15, 20));
        var assigned = service.assignBoh(shifts, List.of(cook), positions());
        assertTrue(assigned.get(0).filled());
        assertTrue(assigned.get(1).filled());

        cook.setSplitShiftEligible(false);
        var withoutSplit = service.assignBoh(shifts, List.of(cook), positions());
        assertEquals(1, withoutSplit.stream().filter(ScheduleEmployeeAssignmentService.Assignment::filled).count());
    }

    @Test
    void pizzaSaladSlotRequiresFlagWithoutAddingCookHeadcount() {
        LocalDate monday = LocalDate.of(2026, 11, 23);
        var pizza = shift(monday, "Pizza Salad", 11, 15);
        var cook = employee(1, "Alex", "Cook", "A??????", true, true);
        var mapping = Map.of("Cook", 1, "Dishwasher", 2, "Pizza Salad", 1);
        assertEquals("No Pizza Salad-qualified employee available",
                service.assignBoh(List.of(pizza), List.of(cook), mapping).getFirst().issue());
        cook.setPizzaSaladEligible(true);
        assertTrue(service.assignBoh(List.of(pizza), List.of(cook), mapping).getFirst().filled());
    }

    @Test
    void openingPrepRequiresOpenerAndCountsTowardWeeklyLimit() {
        LocalDate monday = LocalDate.of(2026, 11, 23);
        var cook = employee(1, "Alex", "Cook", "AAAAAAA", false, true);
        var opening = new ScheduleShiftDraftService.Shift(monday, "BOH", "Cook",
                LocalTime.of(9, 0), LocalTime.of(11, 0), LocalTime.of(19, 0));
        var first = service.assignBoh(List.of(opening), List.of(cook), positions());
        assertEquals("Needs an experienced opener and closer", first.getFirst().issue());
        cook.setCanOpen(true);
        assertTrue(service.assignBoh(List.of(opening), List.of(cook), positions()).getFirst().filled());

        var week = new java.util.ArrayList<ScheduleShiftDraftService.Shift>();
        for (int day = 0; day < 4; day++) week.add(shift(monday.plusDays(day), "Cook", 11, 19));
        week.add(new ScheduleShiftDraftService.Shift(monday.plusDays(4), "BOH", "Cook",
                LocalTime.of(9, 0), LocalTime.of(11, 0), LocalTime.of(19, 0)));
        var result = service.assignBoh(week, List.of(cook), positions());
        assertEquals(4, result.stream().filter(ScheduleEmployeeAssignmentService.Assignment::filled).count());
        assertEquals("Split-shift, 40-hour, or rest limit", result.getLast().issue());
    }

    private ScheduleShiftDraftService.Shift shift(LocalDate date, String role, int start, int end) {
        return new ScheduleShiftDraftService.Shift(date, "BOH", role, LocalTime.of(start, 0), LocalTime.of(end, 0));
    }

    private LabourEmployee employee(int id, String name, String role, String pattern, boolean open, boolean close) {
        LabourEmployee employee = new LabourEmployee();
        employee.setId(id);
        employee.setName(name);
        employee.setLabourGroup("BOH");
        employee.setPositionName(role);
        employee.setPositionId("Dishwasher".equals(role) ? 2 : 1);
        employee.setActive(true);
        employee.setWeeklyAvailability(pattern);
        employee.setEveningStart("16:00");
        employee.setCanOpen(open);
        employee.setCanClose(close);
        return employee;
    }

    private Map<String, Integer> positions() { return Map.of("Cook", 1, "Dishwasher", 2); }
}
