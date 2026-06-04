package db.migration;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

/** Align existing navigation nodes with draggable, label-less MCHS style. */
public class V9__NavNodeRenderStyle extends BaseJavaMigration {

    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    public void migrate(Context context) throws Exception {
        Connection conn = context.getConnection();
        boolean pg = conn.getMetaData().getDatabaseProductName().toLowerCase().contains("postgresql");

        String sql = pg
                ? "SELECT node_id, render_style::text FROM nodes WHERE node_role = 'NAV'"
                : "SELECT node_id, render_style FROM nodes WHERE node_role = 'NAV'";

        try (var st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                String nodeId = rs.getString(1);
                String raw = rs.getString(2);
                ObjectNode style = raw != null && !raw.isBlank()
                        ? (ObjectNode) mapper.readTree(raw)
                        : mapper.createObjectNode();
                style.put("draggable", true);
                style.put("hideIcon", true);
                style.put("fontSize", 0);
                if (!style.has("size")) {
                    style.put("size", nodeId.contains("building") ? 10 : 6);
                }
                if (!style.has("color")) {
                    style.put("color", nodeId.contains("building") ? "#D00000" : "#E85D04");
                }

                String update = pg
                        ? "UPDATE nodes SET render_style = ?::jsonb WHERE node_id = ?"
                        : "UPDATE nodes SET render_style = ? WHERE node_id = ?";
                try (PreparedStatement ps = conn.prepareStatement(update)) {
                    ps.setString(1, mapper.writeValueAsString(style));
                    ps.setString(2, nodeId);
                    ps.executeUpdate();
                }
            }
        }
    }
}
