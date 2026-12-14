package com.hofaabasics.platform.test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.TreeMap;
import java.util.regex.Pattern;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.core.io.FileSystemResource;

/** Step 3.5: every secret-looking setting is a ${NAME} reference without a default, and no URI carries user:password. */
public final class NoSecretsInConfig {

    private static final Pattern SECRET_KEY =
            Pattern.compile("(?i).*(password|secret|jaas|private-key|keyset).*|.*(token|api-?key|credentials?)");
    private static final Pattern PLACEHOLDER = Pattern.compile("^\\$\\{[A-Z0-9_]+}$");          // ${NAME}, nothing else
    private static final Pattern USER_IN_URI = Pattern.compile("://[^/@\\s]+:[^/@\\s]+@");        // scheme://user:pass@host

    /** One line per problem, naming the file and the key, never the value (test output ends up in CI logs). */
    public static List<String> violations(Path resourcesDir) throws IOException {
        var problems = new ArrayList<String>();
        if (!Files.isDirectory(resourcesDir)) return problems;
        try (var files = Files.walk(resourcesDir)) {
            for (Path file : files.filter(NoSecretsInConfig::isSpringConfig).sorted().toList()) {
                String name = resourcesDir.relativize(file).toString();
                flatten(file).forEach((key, value) -> {
                    if (SECRET_KEY.matcher(key).matches() && !PLACEHOLDER.matcher(value).matches()) {
                        problems.add(name + ": " + key + " must be a ${NAME} reference with no default");
                    }
                    if (USER_IN_URI.matcher(value).find()) {
                        problems.add(name + ": " + key + " has a user and password inside a URI");
                    }
                });
            }
        }
        return problems;
    }

    private static boolean isSpringConfig(Path file) {
        String n = file.getFileName().toString();
        return n.startsWith("application") && (n.endsWith(".yml") || n.endsWith(".yaml") || n.endsWith(".properties"));
    }

    /** YAML or .properties, flattened to Spring's keys: spring.datasource.password, hofaa.list[0], ... */
    static Map<String, String> flatten(Path file) throws IOException {
        Properties props;
        if (file.toString().endsWith(".properties")) {
            props = new Properties();
            try (var in = Files.newInputStream(file)) { props.load(in); }
        } else {
            var yaml = new YamlPropertiesFactoryBean();
            yaml.setResources(new FileSystemResource(file));
            props = yaml.getObject();
        }
        var flat = new TreeMap<String, String>();
        props.forEach((k, v) -> flat.put(k.toString(), String.valueOf(v)));
        return flat;
    }

    private NoSecretsInConfig() {}
}