package com.cstav.genshinstrument;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Every JSON file under a module's {@code src/main/resources/assets} and {@code data} folders must be strictly
 * valid JSON. The game skips a language file it can't parse as a whole, losing every string in it, and a trailing
 * comma is enough for that.
 */
class ResourceJsonSyntaxTest {
    private static final TypeAdapter<JsonElement> STRICT_PARSER = new Gson().getAdapter(JsonElement.class);

    @TestFactory
    Stream<DynamicTest> everyResourceJsonIsStrictlyValid() throws IOException {
        final Path root = projectRoot();
        final List<Path> jsonFiles = new ArrayList<>();

        try (final Stream<Path> modules = Files.list(root)) {
            for (final Path module : modules.toList()) {
                for (final String folder : new String[] {"assets", "data"}) {
                    final Path resources = module.resolve("src/main/resources").resolve(folder);
                    if (!Files.isDirectory(resources))
                        continue;

                    try (final Stream<Path> files = Files.walk(resources)) {
                        files.filter((file) -> file.toString().endsWith(".json")).forEach(jsonFiles::add);
                    }
                }
            }
        }

        assertFalse(jsonFiles.isEmpty(), "No resource JSON files found under " + root);

        return jsonFiles.stream().sorted().map((file) ->
            DynamicTest.dynamicTest(root.relativize(file).toString(), () -> assertStrictJson(file))
        );
    }

    private static void assertStrictJson(final Path file) throws IOException {
        // A new JsonReader is strict: no trailing commas, comments or unquoted names
        try (final Reader fileReader = Files.newBufferedReader(file, StandardCharsets.UTF_8);
             final JsonReader reader = new JsonReader(fileReader)) {
            STRICT_PARSER.read(reader);
            assertEquals(JsonToken.END_DOCUMENT, reader.peek(), "Content after the JSON value");
        }
    }

    /**
     * @return The repository root: the closest parent of the working directory with a {@code settings.gradle}
     */
    private static Path projectRoot() {
        Path dir = Path.of("").toAbsolutePath();
        while (dir != null && !Files.exists(dir.resolve("settings.gradle"))) {
            dir = dir.getParent();
        }

        assertNotNull(dir, "No settings.gradle above the working directory");
        return dir;
    }
}
