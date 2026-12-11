package ca.foodinventory.database;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/** Adds recurring employee scheduling preferences without assuming existing availability. */
public class Migration27 implements Migration {
    @Override public int getVersion() { return 27; }

    @Override public void migrate(Connection connection) {
        try (Statement statement = connection.createStatement()) {
            statement.execute("ALTER TABLE labour_employees ADD COLUMN weekly_availability TEXT NOT NULL DEFAULT '???????'");
            statement.execute("ALTER TABLE labour_employees ADD COLUMN evening_start TEXT NOT NULL DEFAULT '16:00'");
            statement.execute("ALTER TABLE labour_employees ADD COLUMN can_open INTEGER NOT NULL DEFAULT 0");
            statement.execute("ALTER TABLE labour_employees ADD COLUMN can_close INTEGER NOT NULL DEFAULT 0");
        } catch (SQLException error) {
            throw new RuntimeException("Failed to run Migration27", error);
        }
    }
}
