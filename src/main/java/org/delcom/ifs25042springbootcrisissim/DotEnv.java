package org.delcom.ifs25042springbootcrisissim;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Loads key-value pairs from a local {@code .env} file into JVM system properties
 * before Spring Boot initializes its environment.
 */
public final class DotEnv {

    private DotEnv() {
    }

    public static void load() {
        load(Path.of(".env"));
    }

    public static void load(Path envPath) {
        if (!Files.exists(envPath)) {
            return;
        }
        try {
            List<String> lines = Files.readAllLines(envPath, StandardCharsets.UTF_8);
            for (String rawLine : lines) {
                parseLine(rawLine);
            }
        } catch (IOException ex) {
            throw new UncheckedIOException("Failed to read .env file: " + envPath, ex);
        }
    }

    private static void parseLine(String rawLine) {
        String line = rawLine.trim();
        if (line.isEmpty() || line.startsWith("#")) {
            return;
        }
        if (line.startsWith("export ")) {
            line = line.substring("export ".length()).trim();
        }
        int equalsIndex = line.indexOf('=');
        if (equalsIndex <= 0) {
            return;
        }
        String key = line.substring(0, equalsIndex).trim();
        String value = stripQuotes(line.substring(equalsIndex + 1).trim());
        if (System.getProperty(key) == null && System.getenv(key) == null) {
            System.setProperty(key, value);
        }
    }

    private static String stripQuotes(String value) {
        if (value.length() >= 2) {
            boolean doubleQuoted = value.startsWith("\"") && value.endsWith("\"");
            boolean singleQuoted = value.startsWith("'") && value.endsWith("'");
            if (doubleQuoted || singleQuoted) {
                return value.substring(1, value.length() - 1);
            }
        }
        return value;
    }

    public static String get(String key, String defaultValue) {
        String prop = System.getProperty(key);
        if (prop != null) {
            return prop;
        }
        String env = System.getenv(key);
        return env != null ? env : defaultValue;
    }
}

