package db.migration;

import java.sql.Connection;
import java.sql.Statement;

import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

public class V4__LevelHierarchy extends BaseJavaMigration {

    @Override
    public void migrate(Context context) throws Exception {
        Connection conn = context.getConnection();
        addColumnIfMissing(conn, "levels", "parent_level_id", "VARCHAR(255)");
        try {
            exec(conn, "ALTER TABLE levels ADD CONSTRAINT fk_levels_parent "
                    + "FOREIGN KEY (parent_level_id) REFERENCES levels (level_id)");
        } catch (Exception ignored) {
            // constraint may already exist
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
