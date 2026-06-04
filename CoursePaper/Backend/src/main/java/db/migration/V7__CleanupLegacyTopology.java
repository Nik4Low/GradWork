package db.migration;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

/**
 * One-time cleanup: legacy {@code main} level tree and duplicate {@code ws01.lab.local} node.
 * Idempotent — safe if data already removed manually or via {@link com.example.Backend.services.TopologyCleanupService}.
 */
public class V7__CleanupLegacyTopology extends BaseJavaMigration {

    private static final String LEGACY_MAIN = "main";
    private static final String DUPLICATE_NODE = "ws01.lab.local";

    @Override
    public void migrate(Context context) throws Exception {
        Connection conn = context.getConnection();
        deleteNodeWithEdges(conn, DUPLICATE_NODE);
        if (levelExists(conn, LEGACY_MAIN)) {
            deleteLevelSubtree(conn, LEGACY_MAIN);
        }
    }

    private void deleteLevelSubtree(Connection conn, String rootLevelId) throws Exception {
        List<String> levelIds = collectSubtreeLevelIds(conn, rootLevelId);
        List<String> floorIds = collectFloorIdsForLevels(conn, levelIds);

        for (String floorId : floorIds) {
            exec(conn, "DELETE FROM edges WHERE floor_id = '" + escape(floorId) + "'");
        }
        for (String levelId : levelIds) {
            exec(conn, "DELETE FROM edges WHERE level_id = '" + escape(levelId) + "'");
        }

        if (tableExists(conn, "floor_slots")) {
            for (String floorId : floorIds) {
                exec(conn, "DELETE FROM floor_slots WHERE floor_id = '" + escape(floorId) + "'");
            }
        }

        for (String floorId : floorIds) {
            exec(conn, "DELETE FROM nodes WHERE floor_id = '" + escape(floorId) + "'");
        }
        for (String levelId : levelIds) {
            exec(conn, "DELETE FROM nodes WHERE level_id = '" + escape(levelId) + "'");
        }

        for (String floorId : floorIds) {
            exec(conn, "DELETE FROM floors WHERE floor_id = '" + escape(floorId) + "'");
        }

        for (String levelId : levelIds) {
            exec(conn, "UPDATE nodes SET target_level_id = NULL WHERE target_level_id = '"
                    + escape(levelId) + "'");
        }

        for (int i = levelIds.size() - 1; i >= 0; i--) {
            exec(conn, "DELETE FROM levels WHERE level_id = '" + escape(levelIds.get(i)) + "'");
        }
    }

    private List<String> collectSubtreeLevelIds(Connection conn, String root) throws Exception {
        List<String> ordered = new ArrayList<>();
        Deque<String> queue = new ArrayDeque<>();
        queue.add(root);
        while (!queue.isEmpty()) {
            String current = queue.removeFirst();
            ordered.add(current);
            try (Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery(
                         "SELECT level_id FROM levels WHERE parent_level_id = '"
                                 + escape(current) + "'")) {
                while (rs.next()) {
                    queue.addLast(rs.getString(1));
                }
            }
        }
        return ordered;
    }

    private List<String> collectFloorIdsForLevels(Connection conn, List<String> levelIds) throws Exception {
        List<String> floorIds = new ArrayList<>();
        for (String levelId : levelIds) {
            try (Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery(
                         "SELECT floor_id FROM floors WHERE level_id = '" + escape(levelId) + "'")) {
                while (rs.next()) {
                    floorIds.add(rs.getString(1));
                }
            }
        }
        return floorIds;
    }

    private void deleteNodeWithEdges(Connection conn, String nodeId) throws Exception {
        if (!nodeExists(conn, nodeId)) {
            return;
        }
        exec(conn, "DELETE FROM edges WHERE source_node_id = '" + escape(nodeId)
                + "' OR target_node_id = '" + escape(nodeId) + "'");
        exec(conn, "DELETE FROM nodes WHERE node_id = '" + escape(nodeId) + "'");
    }

    private boolean levelExists(Connection conn, String levelId) throws Exception {
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(
                     "SELECT 1 FROM levels WHERE level_id = '" + escape(levelId) + "'")) {
            return rs.next();
        }
    }

    private boolean nodeExists(Connection conn, String nodeId) throws Exception {
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(
                     "SELECT 1 FROM nodes WHERE node_id = '" + escape(nodeId) + "'")) {
            return rs.next();
        }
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
