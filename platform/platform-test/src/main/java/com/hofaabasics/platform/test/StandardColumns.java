package com.hofaabasics.platform.test;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import javax.sql.DataSource;

/** Lists business tables missing any of the standard columns from Step 2.6. */
public final class StandardColumns {

    public static final List<String> REQUIRED =
            List.of("tenant_id", "created_at", "created_by", "updated_at", "updated_by");

    // One row per table: "orders.orders" and its column names joined by commas
    private static final String SQL = """
            SELECT t.table_schema || '.' || t.table_name,
                   COALESCE(string_agg(c.column_name, ','), '')
              FROM information_schema.tables t
              LEFT JOIN information_schema.columns c
                     ON c.table_schema = t.table_schema AND c.table_name = t.table_name
             WHERE t.table_schema = ANY (?)
               AND t.table_type = 'BASE TABLE'
             GROUP BY 1
             ORDER BY 1
            """;

    /**
     * @param exempt "schema.table" names that are deliberately different; the caller writes the reason next to each.
     * @return one line per table, e.g. "orders.order_lines  missing created_by, updated_by"
     */
    public static List<String> violations(DataSource dataSource, Set<String> exempt, String... schemas) throws SQLException {
        try (var connection = dataSource.getConnection();
             var statement = connection.prepareStatement(SQL)) {
            statement.setArray(1, connection.createArrayOf("text", schemas));
            var result = new ArrayList<String>();
            try (var rows = statement.executeQuery()) {
                while (rows.next()) {
                    String table = rows.getString(1);
                    if (table.endsWith(".flyway_schema_history") || exempt.contains(table)) continue;
                    Set<String> columns = Set.of(rows.getString(2).split(","));
                    List<String> missing = REQUIRED.stream().filter(c -> !columns.contains(c)).toList();
                    if (!missing.isEmpty()) result.add(table + "  missing " + String.join(", ", missing));
                }
            }
            return result;
        }
    }

    private StandardColumns() {}
}