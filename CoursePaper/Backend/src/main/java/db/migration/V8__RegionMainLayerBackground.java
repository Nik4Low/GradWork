package db.migration;

import java.sql.Connection;
import java.sql.PreparedStatement;

import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

/** Use canonical Kamchatka map background. */
public class V8__RegionMainLayerBackground extends BaseJavaMigration {

    @Override
    public void migrate(Context context) throws Exception {
        Connection conn = context.getConnection();
        try (PreparedStatement ps = conn.prepareStatement(
                "UPDATE levels SET background = ? WHERE level_id = ?")) {
            ps.setString(1, "layers/main_layer.svg");
            ps.setString(2, "region:kam");
            ps.executeUpdate();
        }
    }
}
