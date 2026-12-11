package ca.foodinventory.dao;

import ca.foodinventory.database.DatabaseManager;
import ca.foodinventory.model.LabourEmployee;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.time.LocalDate;

public class LabourEmployeeDao {

    public List<LabourEmployee> findAll() {
        List<LabourEmployee> employees = new ArrayList<>();
        String sql = """
                SELECT
                    le.id, le.name, le.position_id, lp.name AS position_name,
                    lp.labour_group, le.hourly_wage, le.tip_pool_eligible,
                    le.uniform_deduction_applicable, le.active,
                    le.weekly_availability, le.evening_start, le.can_open, le.can_close,
                    le.secondary_position_id, sp.name AS secondary_position_name,
                    le.split_shift_eligible, le.pizza_salad_eligible,
                    (
                        SELECT MAX(effective_date)
                        FROM labour_employee_pay_rates rates
                        WHERE rates.employee_id = le.id
                          AND rates.location_id = le.location_id
                    ) AS pay_rate_effective_date
                FROM labour_employees le
                LEFT JOIN labour_positions lp ON le.position_id = lp.id
                LEFT JOIN labour_positions sp ON le.secondary_position_id = sp.id
                ORDER BY lp.sort_order, le.name
                """;

        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                employees.add(mapRow(resultSet));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to load labour employees", e);
        }

        return employees;
    }

    public void save(LabourEmployee employee) {
        if (employee.getId() > 0) {
            update(employee);
        } else {
            insert(employee);
        }
    }

    private void insert(LabourEmployee employee) {
        String sql = """
                INSERT INTO labour_employees (
                    name, position_id, hourly_wage, tip_pool_eligible,
                    uniform_deduction_applicable, active, weekly_availability,
                    evening_start, can_open, can_close, secondary_position_id,
                    split_shift_eligible, pizza_salad_eligible
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            applyFields(statement, employee);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    employee.setId(keys.getInt(1));
                }
            }
            savePayRate(connection, employee);
        } catch (SQLException e) {
            throw new RuntimeException("Failed to insert labour employee", e);
        }
    }

    private void update(LabourEmployee employee) {
        String sql = """
                UPDATE labour_employees
                SET name = ?,
                    position_id = ?,
                    hourly_wage = ?,
                    tip_pool_eligible = ?,
                    uniform_deduction_applicable = ?,
                    active = ?, weekly_availability = ?, evening_start = ?,
                    can_open = ?, can_close = ?, secondary_position_id = ?,
                    split_shift_eligible = ?, pizza_salad_eligible = ?
                WHERE id = ?
                """;
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            applyFields(statement, employee);
            statement.setInt(14, employee.getId());
            statement.executeUpdate();
            savePayRate(connection, employee);
        } catch (SQLException e) {
            throw new RuntimeException("Failed to update labour employee", e);
        }
    }

    public void deactivate(int id) {
        String sql = "UPDATE labour_employees SET active = 0 WHERE id = ?";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to deactivate labour employee", e);
        }
    }

    private void applyFields(
            PreparedStatement statement,
            LabourEmployee employee
    ) throws SQLException {
        statement.setString(1, employee.getName());
        statement.setInt(2, employee.getPositionId());
        statement.setBigDecimal(3, employee.getHourlyWage());
        statement.setInt(4, employee.isTipPoolEligible() ? 1 : 0);
        statement.setInt(5, employee.isUniformDeductionApplicable() ? 1 : 0);
        statement.setInt(6, employee.isActive() ? 1 : 0);
        statement.setString(7, employee.getWeeklyAvailability());
        statement.setString(8, employee.getEveningStart());
        statement.setInt(9, employee.isCanOpen() ? 1 : 0);
        statement.setInt(10, employee.isCanClose() ? 1 : 0);
        if (employee.getSecondaryPositionId() == null) statement.setNull(11, java.sql.Types.INTEGER);
        else statement.setInt(11, employee.getSecondaryPositionId());
        statement.setInt(12, employee.isSplitShiftEligible() ? 1 : 0);
        statement.setInt(13, employee.isPizzaSaladEligible() ? 1 : 0);
    }

    private LabourEmployee mapRow(ResultSet resultSet) throws SQLException {
        LabourEmployee employee = new LabourEmployee(
                resultSet.getInt("id"),
                resultSet.getString("name"),
                resultSet.getInt("position_id"),
                resultSet.getString("position_name"),
                resultSet.getString("labour_group"),
                getBigDecimal(resultSet, "hourly_wage"),
                getDate(resultSet, "pay_rate_effective_date"),
                resultSet.getInt("tip_pool_eligible") == 1,
                resultSet.getInt("uniform_deduction_applicable") == 1,
                resultSet.getInt("active") == 1
        );
        employee.setWeeklyAvailability(resultSet.getString("weekly_availability"));
        employee.setEveningStart(resultSet.getString("evening_start"));
        employee.setCanOpen(resultSet.getInt("can_open") == 1);
        employee.setCanClose(resultSet.getInt("can_close") == 1);
        int secondaryId = resultSet.getInt("secondary_position_id");
        employee.setSecondaryPositionId(resultSet.wasNull() ? null : secondaryId);
        employee.setSecondaryPositionName(resultSet.getString("secondary_position_name"));
        employee.setSplitShiftEligible(resultSet.getInt("split_shift_eligible") == 1);
        employee.setPizzaSaladEligible(resultSet.getInt("pizza_salad_eligible") == 1);
        return employee;
    }

    private BigDecimal getBigDecimal(ResultSet resultSet, String column) throws SQLException {
        String value = resultSet.getString(column);
        return value == null || value.isBlank() ? BigDecimal.ZERO : new BigDecimal(value);
    }

    private LocalDate getDate(ResultSet resultSet, String column) throws SQLException {
        String value = resultSet.getString(column);
        return value == null || value.isBlank() ? null : LocalDate.parse(value);
    }

    private void savePayRate(Connection connection, LabourEmployee employee) throws SQLException {
        if (employee.getId() <= 0 || employee.getPayRateEffectiveDate() == null) {
            return;
        }
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT INTO labour_employee_pay_rates (
                    location_id, employee_id, hourly_wage, effective_date
                )
                VALUES (1, ?, ?, ?)
                ON CONFLICT(location_id, employee_id, effective_date)
                DO UPDATE SET hourly_wage = excluded.hourly_wage
                """)) {
            statement.setInt(1, employee.getId());
            statement.setBigDecimal(2, employee.getHourlyWage());
            statement.setString(3, employee.getPayRateEffectiveDate().toString());
            statement.executeUpdate();
        }
    }
}
