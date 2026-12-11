package ca.foodinventory.database;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/** Adds a second position and BOH assignment eligibility flags. */
public class Migration28 implements Migration {
    @Override public int getVersion() { return 28; }

    @Override public void migrate(Connection connection) {
        try (Statement statement = connection.createStatement()) {
            statement.execute("ALTER TABLE labour_employees ADD COLUMN secondary_position_id INTEGER REFERENCES labour_positions(id)");
            statement.execute("ALTER TABLE labour_employees ADD COLUMN split_shift_eligible INTEGER NOT NULL DEFAULT 0");
            statement.execute("ALTER TABLE labour_employees ADD COLUMN pizza_salad_eligible INTEGER NOT NULL DEFAULT 0");
        } catch (SQLException error) {
            throw new RuntimeException("Failed to run Migration28", error);
        }
    }
}
