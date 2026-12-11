package ca.foodinventory.dao;

import ca.foodinventory.TestDatabaseSupport;
import ca.foodinventory.database.DatabaseManager;
import ca.foodinventory.model.LabourEmployee;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Statement;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class LabourEmployeeSchedulingProfileTest {
    @TempDir Path directory;

    @Test
    void availabilityAndOpenCloseFlagsPersistAcrossLoads() throws Exception {
        TestDatabaseSupport.useTempSqliteDatabase(directory.resolve("employee-scheduling.db"));
        try (Connection connection = DatabaseManager.getConnection(); Statement statement = connection.createStatement()) {
            statement.execute("INSERT INTO labour_positions (name, labour_group, sort_order) VALUES ('Cook', 'BOH', 1), ('Dishwasher', 'BOH', 2)");
        }
        LabourEmployee employee = new LabourEmployee();
        employee.setName("Alex");
        employee.setPositionId(1);
        employee.setSecondaryPositionId(2);
        employee.setHourlyWage(new BigDecimal("18.00"));
        employee.setPayRateEffectiveDate(LocalDate.of(2026, 11, 19));
        employee.setActive(true);
        employee.setWeeklyAvailability("AAEDE??");
        employee.setEveningStart("17:30");
        employee.setCanOpen(true);
        employee.setCanClose(false);
        employee.setSplitShiftEligible(true);
        employee.setPizzaSaladEligible(true);
        LabourEmployeeDao dao = new LabourEmployeeDao();
        dao.save(employee);

        LabourEmployee loaded = dao.findAll().getFirst();
        assertEquals("AAEDE??", loaded.getWeeklyAvailability());
        assertEquals("17:30", loaded.getEveningStart());
        assertTrue(loaded.isCanOpen());
        assertFalse(loaded.isCanClose());
        assertEquals(2, loaded.getSecondaryPositionId());
        assertEquals("Dishwasher", loaded.getSecondaryPositionName());
        assertTrue(loaded.isSplitShiftEligible());
        assertTrue(loaded.isPizzaSaladEligible());

        loaded.setCanClose(true);
        loaded.setWeeklyAvailability("AAAAAAA");
        dao.save(loaded);
        assertEquals("AAAAAAA", dao.findAll().getFirst().getWeeklyAvailability());
        assertTrue(dao.findAll().getFirst().isCanClose());
    }
}
