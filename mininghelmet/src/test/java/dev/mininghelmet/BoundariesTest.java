package dev.mininghelmet;

import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/** Prevent imports that would tie a common class to one loader or break servers without Luminel. */
final class BoundariesTest {
    private static final Pattern LOADER = Pattern.compile("net\\.(fabricmc|minecraftforge|neoforged)\\.");
    private static final Pattern CLIENT = Pattern.compile(
        "(net\\.minecraft\\.client|dev\\.luminel|dev\\.mininghelmet\\.client)\\.");

    @Test
    void keepPlatformCodeInAdapters() throws IOException {
        Path src = Path.of(System.getProperty("mininghelmet.project"), "src");
        try (var files = Files.walk(src)) {
            for (Path file : files.filter(path -> path.toString().endsWith(".java")).toList()) {
                String path = src.relativize(file).toString().replace('\\', '/');
                if (path.startsWith("test/") || path.contains("/platform/")) {
                    continue;
                }
                String code = Files.readString(file);
                assertFalse(LOADER.matcher(code).find(), path);
                // The GameTests don't ship, and run on a server that would fail on a client class.
                boolean shared = !path.contains("/client/") && !path.startsWith("gametest/");
                assertFalse(shared && CLIENT.matcher(code).find(), path);
            }
        }
    }
}
