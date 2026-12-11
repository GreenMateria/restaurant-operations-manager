package ca.foodinventory.service;

import ca.foodinventory.model.LabourEmployee;

import java.time.Duration;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** Assigns BOH draft slots without changing or persisting the generated shifts. */
public class ScheduleEmployeeAssignmentService {
    public record Assignment(ScheduleShiftDraftService.Shift shift, LabourEmployee employee,
                             String issue, boolean opener, boolean closer) {
        public boolean filled() { return employee != null; }
    }

    private record Slot(int index, ScheduleShiftDraftService.Shift shift, boolean opener, boolean closer) { }

    public List<Assignment> assignBoh(List<ScheduleShiftDraftService.Shift> shifts,
                                      List<LabourEmployee> employees, Map<String, Integer> rolePositions) {
        Assignment[] assignments = new Assignment[shifts.size()];
        for (int index = 0; index < shifts.size(); index++) {
            if (!"BOH".equals(shifts.get(index).department()))
                assignments[index] = new Assignment(shifts.get(index), null, "FOH setup pending", false, false);
        }
        for (var date : shifts.stream().filter(shift -> "BOH".equals(shift.department()))
                .map(ScheduleShiftDraftService.Shift::date).distinct().sorted().toList()) {
            List<Slot> day = new ArrayList<>();
            for (int index = 0; index < shifts.size(); index++) {
                var shift = shifts.get(index);
                if ("BOH".equals(shift.department()) && date.equals(shift.date()))
                    day.add(new Slot(index, shift, false, false));
            }
            LocalTime first = day.stream().map(slot -> slot.shift().start()).min(LocalTime::compareTo).orElseThrow();
            LocalTime last = day.stream().map(slot -> slot.shift().end()).max(LocalTime::compareTo).orElseThrow();
            int opener = anchor(day, employees, rolePositions, first, true);
            int closer = anchor(day, employees, rolePositions, last, false);
            if (opener == closer && day.size() > 1) {
                closer = day.stream().filter(slot -> slot.index() != opener && slot.shift().end().equals(last))
                        .mapToInt(Slot::index).findFirst().orElse(closer);
            }
            int openingIndex = opener;
            int closingIndex = closer;
            day = day.stream().map(slot -> new Slot(slot.index(), slot.shift(),
                    slot.index() == openingIndex, slot.index() == closingIndex)).toList();
            day.stream().sorted(Comparator.comparingInt((Slot slot) -> slot.closer() ? 0 : slot.opener() ? 1 : 2)
                            .thenComparing(slot -> slot.shift().start()).thenComparingInt(Slot::index))
                    .forEach(slot -> assignments[slot.index()] = assign(slot, employees, rolePositions, assignments));
        }
        return List.copyOf(Arrays.asList(assignments));
    }

    private int anchor(List<Slot> day, List<LabourEmployee> employees,
                       Map<String, Integer> rolePositions, LocalTime time, boolean opening) {
        return day.stream().filter(slot -> opening ? slot.shift().start().equals(time)
                        : slot.shift().end().equals(time))
                .sorted(Comparator.comparingInt((Slot slot) -> (int) employees.stream()
                        .filter(employee -> eligible(employee, slot.shift(), rolePositions))
                        .filter(employee -> opening ? employee.isCanOpen() : employee.isCanClose()).count()).reversed()
                        .thenComparingInt(Slot::index))
                .mapToInt(Slot::index).findFirst().orElseThrow();
    }

    private Assignment assign(Slot slot, List<LabourEmployee> employees,
                              Map<String, Integer> rolePositions, Assignment[] assigned) {
        Integer positionId = rolePositions.get(slot.shift().role());
        if (positionId == null) return result(slot, null, "Choose a Labour Setup position for this role");
        var role = employees.stream().filter(LabourEmployee::isActive)
                .filter(employee -> "BOH".equalsIgnoreCase(employee.getLabourGroup()))
                .filter(employee -> employee.getPositionId() == positionId
                        || Integer.valueOf(positionId).equals(employee.getSecondaryPositionId())).toList();
        if (role.isEmpty()) return result(slot, null, "No active employee in this role");
        var available = role.stream().filter(employee -> eligible(employee, slot.shift(), rolePositions)).toList();
        if (available.isEmpty()) return result(slot, null, "Pizza Salad".equals(slot.shift().role())
                ? "No Pizza Salad-qualified employee available" : "No employee available at this time");
        var experienced = available.stream().filter(employee -> (!slot.opener() || employee.isCanOpen())
                && (!slot.closer() || employee.isCanClose())).toList();
        if (experienced.isEmpty()) return result(slot, null,
                slot.opener() && slot.closer() ? "Needs an experienced opener and closer"
                        : slot.opener() ? "Needs an experienced opener" : "Needs an experienced closer");
        var selected = experienced.stream().filter(employee -> fits(employee, slot.shift(), assigned))
                .min(Comparator.comparingDouble((LabourEmployee employee) -> assignedHours(employee, assigned))
                        .thenComparing(LabourEmployee::getName, String.CASE_INSENSITIVE_ORDER)
                        .thenComparingInt(LabourEmployee::getId)).orElse(null);
        return selected == null ? result(slot, null, "Split-shift, 40-hour, or rest limit")
                : result(slot, selected, "");
    }

    private Assignment result(Slot slot, LabourEmployee employee, String issue) {
        return new Assignment(slot.shift(), employee, issue, slot.opener(), slot.closer());
    }

    public String replacementIssue(Assignment target, LabourEmployee employee, List<Assignment> current,
                                   Map<String, Integer> rolePositions) {
        if (employee == null || !eligible(employee, target.shift(), rolePositions))
            return "Role or availability does not match";
        if (target.opener() && !employee.isCanOpen()) return "Employee is not an experienced opener";
        if (target.closer() && !employee.isCanClose()) return "Employee is not an experienced closer";
        Assignment[] others = current.stream().filter(assignment -> assignment != target)
                .toArray(Assignment[]::new);
        return fits(employee, target.shift(), others) ? "" : "Split-shift, 40-hour, or rest limit";
    }

    private boolean eligible(LabourEmployee employee, ScheduleShiftDraftService.Shift shift,
                             Map<String, Integer> rolePositions) {
        if (!employee.isActive() || !"BOH".equalsIgnoreCase(employee.getLabourGroup())
                || !(Integer.valueOf(employee.getPositionId()).equals(rolePositions.get(shift.role()))
                || employee.getSecondaryPositionId() != null
                && employee.getSecondaryPositionId().equals(rolePositions.get(shift.role())))) return false;
        if ("Pizza Salad".equals(shift.role()) && !employee.isPizzaSaladEligible()) return false;
        String pattern = employee.getWeeklyAvailability();
        if (pattern == null || pattern.length() != 7) return false;
        char day = pattern.charAt(shift.date().getDayOfWeek().getValue() - 1);
        if (day == 'A') return true;
        if (day != 'E') return false;
        try { return !shift.start().isBefore(LocalTime.parse(employee.getEveningStart())); }
        catch (RuntimeException error) { return false; }
    }

    private boolean fits(LabourEmployee employee, ScheduleShiftDraftService.Shift shift, Assignment[] assigned) {
        if (assignedHours(employee, assigned) + shift.paidHours() > 40.0001) return false;
        int sameDay = 0;
        for (Assignment assignment : assigned) {
            if (assignment == null || assignment.employee() == null
                    || assignment.employee().getId() != employee.getId()) continue;
            var other = assignment.shift();
            if (other.date().equals(shift.date())) {
                sameDay++;
                if (!employee.isSplitShiftEligible() || sameDay >= 2) return false;
                long gapMinutes = !shift.start().isBefore(other.end())
                        ? Duration.between(other.end(), shift.start()).toMinutes()
                        : !other.start().isBefore(shift.end())
                        ? Duration.between(shift.end(), other.start()).toMinutes() : -1;
                if (gapMinutes < 0) return false;
                continue;
            }
            long rest = shift.date().isAfter(other.date())
                    ? Duration.between(other.date().atTime(other.end()), shift.date().atTime(shift.start())).toHours()
                    : Duration.between(shift.date().atTime(shift.end()), other.date().atTime(other.start())).toHours();
            if (rest < 10) return false;
        }
        return true;
    }

    private double assignedHours(LabourEmployee employee, Assignment[] assigned) {
        double hours = 0;
        for (Assignment assignment : assigned) {
            if (assignment != null && assignment.employee() != null
                    && assignment.employee().getId() == employee.getId()) hours += assignment.shift().paidHours();
        }
        return hours;
    }
}
