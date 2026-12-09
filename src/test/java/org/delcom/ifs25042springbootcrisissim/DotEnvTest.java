package org.delcom.ifs25042springbootcrisissim;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DotEnvTest {

    private final List<String> keysToClear = new ArrayList<>();

    @AfterEach
    void cleanupProperties() {
        for (String key : keysToClear) {
            System.clearProperty(key);
        }
        keysToClear.clear();
    }

    @Test
    void loadParsesVariousLinesAndRespectsExistingProperties(@TempDir Path tempDir) throws Exception {
        keysToClear.addAll(List.of("TEST_A", "TEST_B", "TEST_C", "TEST_D", "TEST_SHORT", "TEST_E", "TEST_EXISTING"));
        System.setProperty("TEST_EXISTING", "keep-me");

        Path envFile = tempDir.resolve(".env");
        Files.writeString(envFile, """
                # Comment line

                INVALID_LINE_NO_EQUALS
                =emptykey
                TEST_A=plain_value
                export TEST_B="double quoted"
                TEST_C='single quoted'
                TEST_D="mismatch'
                TEST_SHORT=x
                TEST_E='mismatch2"
                TEST_EXISTING=override-attempt
                PATH=should-not-override-os-env
                """);

        DotEnv.load(envFile);

        assertEquals("plain_value", DotEnv.get("TEST_A", "fallback"));
        assertEquals("double quoted", DotEnv.get("TEST_B", "fallback"));
        assertEquals("single quoted", DotEnv.get("TEST_C", "fallback"));
        assertEquals("\"mismatch'", DotEnv.get("TEST_D", "fallback"));
        assertEquals("x", DotEnv.get("TEST_SHORT", "fallback"));
        assertEquals("'mismatch2\"", DotEnv.get("TEST_E", "fallback"));
        assertEquals("keep-me", DotEnv.get("TEST_EXISTING", "fallback"));
        assertEquals("fallback", DotEnv.get("NON_EXISTENT_KEY_XYZ_123", "fallback"));
        DotEnv.get("PATH", "fallback");
    }

    @Test
    void loadIgnoresMissingFileAndHandlesDirectoryReadFailure(@TempDir Path tempDir) {
        DotEnv.load(tempDir.resolve("missing.env"));
        assertNull(DotEnv.get("NON_EXISTENT_KEY_XYZ_123", null));

        // Directory exists, so reading it as a regular file triggers IOException -> UncheckedIOException
        assertThrows(UncheckedIOException.class, () -> DotEnv.load(tempDir));
    }

    @Test
    void loadDefaultDotEnvDoesNotThrow() {
        DotEnv.load();
    }
}
