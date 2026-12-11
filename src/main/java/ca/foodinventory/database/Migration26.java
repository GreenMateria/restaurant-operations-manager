package ca.foodinventory.database;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/** Allows one sold POS item to consume several distinct inventory products. */
public class Migration26 implements Migration {
    @Override
    public int getVersion() { return 26; }

    @Override
    public void migrate(Connection connection) {
        try (Statement statement = connection.createStatement()) {
            statement.execute("""
                    CREATE TABLE alcohol_sales_mappings_v26 (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        pos_sku TEXT NOT NULL,
                        pos_item_name TEXT,
                        reporting_category TEXT NOT NULL,
                        product_id INTEGER NOT NULL REFERENCES products(id),
                        quantity_per_sale REAL NOT NULL DEFAULT 0,
                        unit TEXT NOT NULL,
                        active INTEGER NOT NULL DEFAULT 1,
                        location_id INTEGER NOT NULL DEFAULT 1,
                        UNIQUE(location_id, pos_sku, product_id)
                    )
                    """);
            statement.execute("""
                    INSERT INTO alcohol_sales_mappings_v26
                        (id, pos_sku, pos_item_name, reporting_category, product_id,
                         quantity_per_sale, unit, active, location_id)
                    SELECT id, pos_sku, pos_item_name, reporting_category, product_id,
                           quantity_per_sale, unit, active, location_id
                    FROM alcohol_sales_mappings
                    """);
            statement.execute("DROP TABLE alcohol_sales_mappings");
            statement.execute("ALTER TABLE alcohol_sales_mappings_v26 RENAME TO alcohol_sales_mappings");
            statement.execute("CREATE INDEX idx_alcohol_sales_mappings_product ON alcohol_sales_mappings(product_id)");
            statement.execute("CREATE INDEX idx_alcohol_sales_mappings_category_active ON alcohol_sales_mappings(reporting_category, active)");
            statement.execute("CREATE INDEX idx_alcohol_sales_mappings_location_id ON alcohol_sales_mappings(location_id)");
        } catch (SQLException e) {
            throw new RuntimeException("Failed to run Migration26", e);
        }
    }
}
