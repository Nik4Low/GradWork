package db.migration;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

/**
 * Phase 3.6: normalize topology schema (3NF).
 * - level_kind, node_role, pos_x/y on nodes, target_level_id (rename from child_layer_id)
 * - floor.background, sort_order; edges.floor_id; drop JSONB edges on levels/floors; drop layouts
 */
public class V6__NormalizeTopology extends BaseJavaMigration {

    @Override
    public void migrate(Context context) throws Exception {
        Connection conn = context.getConnection();

        addColumnIfMissing(conn, "levels", "level_kind", "VARCHAR(32)");
        addColumnIfMissing(conn, "floors", "background", "VARCHAR(512)");
        addColumnIfMissing(conn, "floors", "sort_order", "INTEGER");
        addColumnIfMissing(conn, "nodes", "pos_x", "DOUBLE PRECISION");
        addColumnIfMissing(conn, "nodes", "pos_y", "DOUBLE PRECISION");
        addColumnIfMissing(conn, "nodes", "node_role", "VARCHAR(32)");
        addColumnIfMissing(conn, "nodes", "target_level_id", "VARCHAR(255)");
        addColumnIfMissing(conn, "edges", "floor_id", "VARCHAR(255)");

        migrateLevelKind(conn);
        migrateTargetLevel(conn);
        migrateLayoutsToNodes(conn);
        migrateNodeRoles(conn);
        migrateFloorSortOrder(conn);

        try {
            exec(conn, "ALTER TABLE edges ADD CONSTRAINT fk_edges_floor "
                    + "FOREIGN KEY (floor_id) REFERENCES floors (floor_id)");
        } catch (Exception ignored) {
        }
        try {
            exec(conn, "ALTER TABLE nodes ADD CONSTRAINT fk_nodes_target_level "
                    + "FOREIGN KEY (target_level_id) REFERENCES levels (level_id)");
        } catch (Exception ignored) {
        }

        dropColumnIfExists(conn, "nodes", "child_layer_id");
        dropColumnIfExists(conn, "levels", "edges");
        dropColumnIfExists(conn, "floors", "edges");

        if (tableExists(conn, "layouts")) {
            exec(conn, "DROP TABLE layouts");
        }
    }

    private void migrateLevelKind(Connection conn) throws Exception {
        if (!columnExists(conn, "levels", "level_type")) {
            return;
        }
        exec(conn, """
                UPDATE levels SET level_kind = CASE
                    WHEN level_id = 'main' OR level_type = 'region' THEN 'REGION'
                    WHEN level_type = 'district' THEN 'DISTRICT'
                    WHEN level_type = 'object' THEN 'SETTLEMENT'
                    WHEN level_type = 'building' THEN 'BUILDING'
                    WHEN level_type = 'floor' THEN 'LAYER'
                    WHEN level_type = 'layer' AND background LIKE '%dist_layers%' THEN 'DISTRICT'
                    WHEN level_type = 'layer' AND background LIKE '%local_layers%' THEN 'SETTLEMENT'
                    ELSE 'LAYER'
                END
                WHERE level_kind IS NULL
                """);
        exec(conn, "UPDATE levels SET level_kind = 'LAYER' WHERE level_kind IS NULL");
    }

    private void migrateTargetLevel(Connection conn) throws Exception {
        if (columnExists(conn, "nodes", "child_layer_id")) {
            exec(conn, """
                    UPDATE nodes SET target_level_id = child_layer_id
                    WHERE target_level_id IS NULL AND child_layer_id IS NOT NULL
                    """);
        }
    }

    private void migrateLayoutsToNodes(Connection conn) throws Exception {
        if (!tableExists(conn, "layouts")) {
            return;
        }
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(
                     "SELECT node_id, x, y FROM layouts WHERE node_id IS NOT NULL")) {
            while (rs.next()) {
                String nodeId = rs.getString("node_id");
                double x = rs.getDouble("x");
                double y = rs.getDouble("y");
                exec(conn, "UPDATE nodes SET pos_x = " + x + ", pos_y = " + y
                        + " WHERE node_id = '" + escape(nodeId) + "' AND pos_x IS NULL");
            }
        }
    }

    private void migrateNodeRoles(Connection conn) throws Exception {
        exec(conn, """
                UPDATE nodes SET node_role = CASE
                    WHEN device_type IS NOT NULL AND device_type <> '' THEN 'DEVICE'
                    WHEN target_level_id IS NOT NULL THEN 'NAV'
                    WHEN floor_id IS NOT NULL THEN 'ROOM'
                    ELSE 'GENERIC'
                END
                WHERE node_role IS NULL
                """);
    }

    private void migrateFloorSortOrder(Connection conn) throws Exception {
        exec(conn, """
                UPDATE floors SET sort_order = floor_number
                WHERE sort_order IS NULL AND floor_number IS NOT NULL
                """);
    }

    private void addColumnIfMissing(Connection conn, String table, String column, String type) throws Exception {
        if (!columnExists(conn, table, column)) {
            exec(conn, "ALTER TABLE " + table + " ADD COLUMN " + column + " " + type);
        }
    }

    private void dropColumnIfExists(Connection conn, String table, String column) throws Exception {
        if (columnExists(conn, table, column)) {
            exec(conn, "ALTER TABLE " + table + " DROP COLUMN " + column);
        }
    }

    private boolean columnExists(Connection conn, String table, String column) throws Exception {
        var rs = conn.getMetaData().getColumns(null, null, table.toUpperCase(), column.toUpperCase());
        if (rs.next()) {
            return true;
        }
        rs = conn.getMetaData().getColumns(null, null, table.toLowerCase(), column.toLowerCase());
        return rs.next();
    }

    private boolean tableExists(Connection conn, String table) throws Exception {
        var rs = conn.getMetaData().getTables(null, null, table.toUpperCase(), new String[]{"TABLE"});
        if (rs.next()) {
            return true;
        }
        rs = conn.getMetaData().getTables(null, null, table.toLowerCase(), new String[]{"TABLE"});
        return rs.next();
    }

    private void exec(Connection conn, String sql) throws Exception {
        try (Statement st = conn.createStatement()) {
            st.execute(sql);
        }
    }

    private static String escape(String value) {
        return value.replace("'", "''");
    }
}
