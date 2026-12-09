package com.hofaabasics.platform.test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/** Finds every error code a service can return, and every code documented in contracts/errors.md. */
public final class ErrorCatalog {
    // super("OUT_OF_STOCK", ErrorKind.CONFLICT, ...) -> OUT_OF_STOCK
    private static final Pattern DOMAIN_EXCEPTION = Pattern.compile("super\\(\\s*\"([A-Z][A-Z0-9_]+)\"\\s*,\\s*ErrorKind\\.");
    // "ux_price_live", "SKU_EXISTS" in a ConstraintCodes bean -> SKU_EXISTS
    private static final Pattern CONSTRAINT_CODE = Pattern.compile("\"(?:pk|uk|ux|fk|ck|ex)_[a-z0-9_]+\"\\s*,\\s*\"([A-Z][A-Z0-9_]+)\"");
    // `OUT_OF_STOCK` in the markdown table
    private static final Pattern CODE_IN_DOC = Pattern.compile("`([A-Z][A-Z0-9_]+)`");

    public static Set<String> codesInSource(Path sourceRoot) throws IOException {
        Set<String> codes = new TreeSet<>();
        try (Stream<Path> files = Files.walk(sourceRoot)) {
            for (Path file : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                String source = Files.readString(file);
                for (Pattern pattern : List.of(DOMAIN_EXCEPTION, CONSTRAINT_CODE)) {
                    Matcher m = pattern.matcher(source);
                    while (m.find()) codes.add(m.group(1));
                }
            }
        }
        return codes;
    }

    public static Set<String> codesInDoc(Path errorsMd) throws IOException {
        Set<String> codes = new TreeSet<>();
        Matcher m = CODE_IN_DOC.matcher(Files.readString(errorsMd));
        while (m.find()) codes.add(m.group(1));
        return codes;
    }

    private ErrorCatalog() {}
}