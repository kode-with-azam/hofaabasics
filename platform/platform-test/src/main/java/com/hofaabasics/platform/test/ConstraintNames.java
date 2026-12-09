package com.hofaabasics.platform.test;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import javax.sql.DataSource;

/** Lists constraints and indexes whose names do not follow the pk_/uk_/ux_/fk_/ck_/ex_/ix_ convention (Step 2.10). */
public final class ConstraintNames {

    private static final String SQL = """
            SELECT n.nspname || '.' || t.relname || '  constraint ' || c.conname
              FROM pg_constraint c
              JOIN pg_class t     ON t.oid = c.conrelid
              JOIN pg_namespace n ON n.oid = t.relnamespace
             WHERE n.nspname = ANY (?)
               AND t.relname <> 'flyway_schema_history'
               AND c.contype <> 'n'          -- Postgres 18 records NOT NULL as constraints; the error names the column anyway
               AND c.conname !~ '^(pk|uk|fk|ck|ex)_'
            UNION ALL
            SELECT schemaname || '.' || tablename || '  index ' || indexname
              FROM pg_indexes
             WHERE schemaname = ANY (?)
               AND tablename <> 'flyway_schema_history'
               AND indexname !~ '^(pk|uk|ux|ix|ex)_'
             ORDER BY 1
            """;

    /** Returns one line per badly named constraint or index, e.g. "pricing.promotion  constraint promotion_sale_cents_check". */
    public static List<String> violations(DataSource dataSource, String... schemas) throws SQLException {
        try (var connection = dataSource.getConnection();
             var statement = connection.prepareStatement(SQL)) {
            var schemaArray = connection.createArrayOf("text", schemas);
            statement.setArray(1, schemaArray);
            statement.setArray(2, schemaArray);
            var result = new ArrayList<String>();
            try (var rows = statement.executeQuery()) {
                while (rows.next()) result.add(rows.getString(1));
            }
            return result;
        }
    }

    private ConstraintNames() {}
}