package db.migration;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

/**
 * Phase 1: device_props + render_style JSON columns; floor_nodes merged into nodes.
 */
public class V2__NodeRefactor extends BaseJavaMigration {

    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    public void migrate(Context context) throws Exception {
        Connection conn = context.getConnection();
        boolean pg = conn.getMetaData().getDatabaseProductName().toLowerCase().contains("postgresql");
        String jsonType = pg ? "JSONB" : "JSON";

        addColumnIfMissing(conn, "nodes", "device_props", jsonType);
        addColumnIfMissing(conn, "nodes", "render_style", jsonType);
        addColumnIfMissing(conn, "nodes", "floor_id", "VARCHAR(255)");

        migrateExistingNodes(conn);
        migrateFloorNodes(conn);
        migrateLayouts(conn);

        try {
            exec(conn, "ALTER TABLE nodes ADD CONSTRAINT fk_nodes_floor FOREIGN KEY (floor_id) REFERENCES floors (floor_id)");
        } catch (Exception ignored) {
            // constraint may already exist
        }

        dropColumnIfExists(conn, "layouts", "floor_node_id");
        exec(conn, "DROP TABLE IF EXISTS floor_nodes");

        dropLegacyNodeColumns(conn);
    }

    private void addColumnIfMissing(Connection conn, String table, String column, String type) throws Exception {
        if (!columnExists(conn, table, column)) {
            exec(conn, "ALTER TABLE " + table + " ADD COLUMN " + column + " " + type);
        }
    }

    private void migrateExistingNodes(Connection conn) throws Exception {
        if (!columnExists(conn, "nodes", "shape")) {
            return;
        }
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM nodes")) {
            while (rs.next()) {
                ObjectNode render = mapper.createObjectNode();
                put(render, "shape", rs.getString("shape"));
                put(render, "color", rs.getString("color"));
                putInt(render, "size", rs.getObject("size"));
                put(render, "icon", rs.getString("icon"));
                putBool(render, "hideIcon", rs.getObject("hide_icon"));
                putBool(render, "draggable", rs.getObject("draggable"));
                putInt(render, "borderRadius", rs.getObject("border_radius"));
                putInt(render, "strokeWidth", rs.getObject("stroke_width"));
                put(render, "strokeColor", rs.getString("stroke_color"));
                put(render, "strokeDasharray", rs.getString("stroke_dasharray"));
                put(render, "labelDirection", rs.getString("label_direction"));
                put(render, "labelPosition", rs.getString("label_position"));
                put(render, "fontFamily", rs.getString("font_family"));
                put(render, "fontColor", rs.getString("font_color"));
                putInt(render, "fontSize", rs.getObject("font_size"));

                ObjectNode device = mapper.createObjectNode();
                put(device, "routerAdminUsername", rs.getString("router_admin_username"));
                put(device, "routerAdminPassword", rs.getString("router_admin_password"));
                put(device, "routerAdminUrl", rs.getString("router_admin_url"));
                put(device, "serverDomainName", rs.getString("server_domain_name"));
                put(device, "serverDns", rs.getString("server_dns"));
                put(device, "serverDhcp", rs.getString("server_dhcp"));
                putInt(device, "serverConnectedStations", rs.getObject("server_connected_stations"));
                put(device, "serverRemoteEndpoint", rs.getString("server_remote_endpoint"));
                put(device, "workstationRole", rs.getString("workstation_role"));
                put(device, "workstationDomain", rs.getString("workstation_domain"));
                put(device, "workstationLastActivity", rs.getString("workstation_last_activity"));
                put(device, "workstationRemoteEndpoint", rs.getString("workstation_remote_endpoint"));
                put(device, "addressingType", rs.getString("addressing_type"));
                put(device, "subnetMask", rs.getString("subnet_mask"));
                put(device, "gateway", rs.getString("gateway"));
                put(device, "dnsServers", rs.getString("dns_servers"));
                put(device, "domainGroup", rs.getString("domain_group"));
                putInt(device, "switchPortCount", rs.getObject("switch_port_count"));
                put(device, "switchVlanConfig", rs.getString("switch_vlan_config"));
                put(device, "switchManagementIp", rs.getString("switch_management_ip"));

                String nodeId = rs.getString("node_id");
                String renderJson = mapper.writeValueAsString(render);
                String deviceJson = mapper.writeValueAsString(device);
                exec(conn, "UPDATE nodes SET render_style = '" + escape(renderJson) + "', device_props = '" + escape(deviceJson) + "' WHERE node_id = '" + escape(nodeId) + "'");
            }
        }
    }

    private void migrateFloorNodes(Connection conn) throws Exception {
        if (!tableExists(conn, "floor_nodes")) {
            return;
        }
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM floor_nodes")) {
            while (rs.next()) {
                ObjectNode render = mapper.createObjectNode();
                put(render, "shape", rs.getString("shape"));
                put(render, "color", rs.getString("color"));
                putInt(render, "size", rs.getObject("size"));
                put(render, "icon", rs.getString("icon"));
                putBool(render, "hideIcon", rs.getObject("hide_icon"));
                putBool(render, "draggable", rs.getObject("draggable"));
                putInt(render, "borderRadius", rs.getObject("border_radius"));
                putInt(render, "strokeWidth", rs.getObject("stroke_width"));
                put(render, "strokeColor", rs.getString("stroke_color"));
                put(render, "strokeDasharray", rs.getString("stroke_dasharray"));
                put(render, "labelDirection", rs.getString("label_direction"));
                put(render, "labelPosition", rs.getString("label_position"));
                put(render, "fontFamily", rs.getString("font_family"));
                put(render, "fontColor", rs.getString("font_color"));
                putInt(render, "fontSize", rs.getObject("font_size"));

                String nodeId = rs.getString("floor_node_id");
                String floorId = rs.getString("floor_id");
                String name = rs.getString("name");
                String childLayerId = rs.getString("child_layer_id");
                String renderJson = mapper.writeValueAsString(render);
                String childSql = childLayerId == null ? "NULL" : "'" + escape(childLayerId) + "'";

                exec(conn, "INSERT INTO nodes (node_id, floor_id, name, render_style, device_props, child_layer_id) VALUES ('"
                        + escape(nodeId) + "','" + escape(floorId) + "','" + escape(name) + "','"
                        + escape(renderJson) + "','{}'," + childSql + ")");
            }
        }
    }

    private void migrateLayouts(Connection conn) throws Exception {
        if (!columnExists(conn, "layouts", "floor_node_id")) {
            return;
        }
        exec(conn, "UPDATE layouts SET node_id = floor_node_id WHERE floor_node_id IS NOT NULL AND node_id IS NULL");
    }

    private void dropLegacyNodeColumns(Connection conn) throws Exception {
        String[] cols = {
                "shape", "color", "size", "icon", "hide_icon", "draggable", "border_radius",
                "stroke_width", "stroke_color", "stroke_dasharray", "label_direction", "label_position",
                "font_family", "font_color", "font_size", "router_admin_username", "router_admin_password",
                "router_admin_url", "server_domain_name", "server_dns", "server_dhcp", "server_connected_stations",
                "server_remote_endpoint", "workstation_role", "workstation_domain", "workstation_last_activity",
                "workstation_remote_endpoint", "addressing_type", "subnet_mask", "gateway", "dns_servers",
                "domain_group", "switch_port_count", "switch_vlan_config", "switch_management_ip"
        };
        for (String col : cols) {
            dropColumnIfExists(conn, "nodes", col);
        }
    }

    private void exec(Connection conn, String sql) throws Exception {
        try (Statement st = conn.createStatement()) {
            st.execute(sql);
        }
    }

    private boolean tableExists(Connection conn, String table) throws Exception {
        var rs = conn.getMetaData().getTables(null, null, table.toUpperCase(), new String[]{"TABLE"});
        if (rs.next()) return true;
        rs = conn.getMetaData().getTables(null, null, table.toLowerCase(), new String[]{"TABLE"});
        return rs.next();
    }

    private boolean columnExists(Connection conn, String table, String column) throws Exception {
        var rs = conn.getMetaData().getColumns(null, null, table.toUpperCase(), column.toUpperCase());
        if (rs.next()) return true;
        rs = conn.getMetaData().getColumns(null, null, table.toLowerCase(), column.toLowerCase());
        return rs.next();
    }

    private void dropColumnIfExists(Connection conn, String table, String column) throws Exception {
        if (columnExists(conn, table, column)) {
            exec(conn, "ALTER TABLE " + table + " DROP COLUMN " + column);
        }
    }

    private static String escape(String value) {
        return value == null ? "" : value.replace("'", "''");
    }

    private static void put(ObjectNode node, String field, String value) {
        if (value != null) node.put(field, value);
    }

    private static void putInt(ObjectNode node, String field, Object value) {
        if (value != null) node.put(field, ((Number) value).intValue());
    }

    private static void putBool(ObjectNode node, String field, Object value) {
        if (value != null) node.put(field, (Boolean) value);
    }
}
