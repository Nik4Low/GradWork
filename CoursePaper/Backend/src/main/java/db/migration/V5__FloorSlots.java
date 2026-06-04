package db.migration;

import java.sql.Connection;
import java.sql.Statement;

import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

public class V5__FloorSlots extends BaseJavaMigration {

    @Override
    public void migrate(Context context) throws Exception {
        Connection conn = context.getConnection();
        exec(conn, """
                CREATE TABLE IF NOT EXISTS floor_slots (
                    slot_id VARCHAR(255) NOT NULL PRIMARY KEY,
                    floor_id VARCHAR(255) NOT NULL,
                    slot_number INTEGER,
                    x DOUBLE PRECISION NOT NULL,
                    y DOUBLE PRECISION NOT NULL,
                    label VARCHAR(255),
                    room_label VARCHAR(255)
                )""");
        try {
            exec(conn, "ALTER TABLE floor_slots ADD CONSTRAINT fk_floor_slots_floor "
                    + "FOREIGN KEY (floor_id) REFERENCES floors (floor_id)");
        } catch (Exception ignored) {
        }
        addColumnIfMissing(conn, "nodes", "slot_id", "VARCHAR(255)");
        try {
            exec(conn, "ALTER TABLE nodes ADD CONSTRAINT fk_nodes_slot "
                    + "FOREIGN KEY (slot_id) REFERENCES floor_slots (slot_id)");
        } catch (Exception ignored) {
        }
    }

    private void addColumnIfMissing(Connection conn, String table, String column, String type) throws Exception {
        if (!columnExists(conn, table, column)) {
            exec(conn, "ALTER TABLE " + table + " ADD COLUMN " + column + " " + type);
        }
    }

    private boolean columnExists(Connection conn, String table, String column) throws Exception {
        var rs = conn.getMetaData().getColumns(null, null, table.toUpperCase(), column.toUpperCase());
        if (rs.next()) return true;
        rs = conn.getMetaData().getColumns(null, null, table.toLowerCase(), column.toLowerCase());
        return rs.next();
    }

    private void exec(Connection conn, String sql) throws Exception {
        try (Statement st = conn.createStatement()) {
            st.execute(sql);
        }
    }
}
