package com.hofaabasics.platform.error;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Turns "this insert broke constraint X" into the error code the API promises in contracts/errors.md. */
public class ConstraintErrors {

    public static final String FALLBACK = "DATA_CONFLICT";

    private static final Logger log = LoggerFactory.getLogger(ConstraintErrors.class);
    // Postgres: ... violates unique constraint "ux_price_live"   (also check, foreign key, exclusion)
    private static final Pattern POSTGRES = Pattern.compile("constraint \"([^\"]+)\"");
    // MongoDB:  E11000 duplicate key error collection: storefront.products index: ux_products_tenant_sku_live dup key: ...
    private static final Pattern MONGO = Pattern.compile("index: (\\S+)");

    private final Map<String, String> codes;

    public ConstraintErrors(List<ConstraintCodes> sources) {
        var all = new HashMap<String, String>();
        for (var source : sources) {
            source.codes().forEach((name, code) -> {
                var previous = all.putIfAbsent(name, code);
                if (previous != null && !previous.equals(code)) {
                    throw new IllegalStateException("constraint " + name + " is mapped to both " + previous + " and " + code);
                }
            });
        }
        this.codes = Map.copyOf(all);
    }

    /** The constraint or index name inside the exception chain, if the database gave one. */
    public Optional<String> constraintName(Throwable error) {
        for (Throwable t = error; t != null; t = t.getCause()) {
            String message = t.getMessage();
            if (message == null) continue;
            var postgres = POSTGRES.matcher(message);
            if (postgres.find()) return Optional.of(postgres.group(1));
            var mongo = MONGO.matcher(message);
            if (mongo.find()) return Optional.of(mongo.group(1));
        }
        return Optional.empty();
    }

    /** The public error code; never the constraint name itself, which stays in the log. */
    public String codeFor(Throwable error) {
        var name = constraintName(error);
        if (name.isEmpty()) {
            log.warn("data conflict without a constraint name", error);
            return FALLBACK;
        }
        var code = codes.get(name.get());
        if (code == null) {
            log.warn("unmapped constraint {}: add it to the owning module's ConstraintCodes bean", name.get());
            return FALLBACK;
        }
        return code;
    }
}