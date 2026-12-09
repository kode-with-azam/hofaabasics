package com.hofaabasics.platform.test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/** Finds every DomainException code in a service's source, and every code documented in contracts/errors.md. */
public final class ErrorCatalog {
    // super("OUT_OF_STOCK", ErrorKind.CONFLICT, ...) -> OUT_OF_STOCK
    private static final Pattern CODE_IN_SOURCE = Pattern.compile("super\\(\\s*\"([A-Z][A-Z0-9_]+)\"\\s*,\\s*ErrorKind\\.");
    // `OUT_OF_STOCK` in the markdown table
    private static final Pattern CODE_IN_DOC = Pattern.compile("`([A-Z][A-Z0-9_]+)`");

    public static Set<String> codesInSource(Path sourceRoot) throws IOException {
        Set<String> codes = new TreeSet<>();
        try (Stream<Path> files = Files.walk(sourceRoot)) {
            for (Path file : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                Matcher m = CODE_IN_SOURCE.matcher(Files.readString(file));
                while (m.find()) codes.add(m.group(1));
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