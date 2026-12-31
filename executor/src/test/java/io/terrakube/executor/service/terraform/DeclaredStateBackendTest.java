package io.terrakube.executor.service.terraform;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DeclaredStateBackendTest {

    @TempDir
    Path directory;

    @ParameterizedTest
    @ValueSource(strings = {"gcs", "s3", "azurerm", "http", "pg"})
    void acceptsABackendThatOutlivesTheRun(String type) throws Exception {
        record(directory.resolve(".terraform"), type);

        assertEquals(Optional.empty(), refusal(Map.of()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"local", "cloud", "remote"})
    void refusesABackendThatDoesNotKeepTheState(String type) throws Exception {
        record(directory.resolve(".terraform"), type);

        assertTrue(refusal(Map.of()).orElseThrow().contains(type));
    }

    @Test
    void refusesCodeWithoutABackend() throws Exception {
        assertTrue(refusal(null).orElseThrow().contains("declares no state backend"));
    }

    @Test
    void readsTheConfiguredDataDirectory() throws Exception {
        record(directory.resolve("data"), "gcs");

        assertEquals(Optional.empty(), refusal(Map.of("TF_DATA_DIR", "data")));
        assertEquals(Optional.empty(), refusal(Map.of("TF_DATA_DIR", directory.resolve("data").toString())));
        assertTrue(refusal(Map.of()).isPresent());
    }

    @Test
    void failsWhenTheRecordCannotBeRead() throws Exception {
        Files.createDirectories(directory.resolve(".terraform"));
        Files.writeString(directory.resolve(".terraform/terraform.tfstate"), "{not json");

        assertThrows(IOException.class, () -> refusal(Map.of()));
    }

    private Optional<String> refusal(Map<String, String> environment) throws IOException {
        return DeclaredStateBackend.refusal(directory.toFile(), environment, new ObjectMapper());
    }

    private static void record(Path dataDirectory, String type) throws IOException {
        Files.createDirectories(dataDirectory);
        Files.writeString(dataDirectory.resolve("terraform.tfstate"), "{\"backend\":{\"type\":\"" + type + "\"}}");
    }
}
