package io.terrakube.executor.service.terraform;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.File;
import java.io.IOException;
import java.util.Map;
import java.util.Optional;

/**
 * Checks the backend that {@code init} configured for a workspace with an external state backend. It is read from
 * the data directory, where Terraform records it once every override file and argument is applied.
 */
final class DeclaredStateBackend {

    private DeclaredStateBackend() {
    }

    /** Why the backend cannot hold the state, or nothing when it can. */
    static Optional<String> refusal(File workingDirectory, Map<String, String> environment, ObjectMapper objectMapper)
            throws IOException {
        String type = type(workingDirectory, environment, objectMapper);
        return switch (type) {
            case "" -> refused("the code declares no state backend, so the state would be lost when the run ends");
            case "local" -> refused("the code declares a local backend, so the state would be lost when the run ends");
            case "cloud", "remote" -> refused("the code declares a " + type
                    + " backend, which starts runs instead of only storing the state");
            default -> Optional.empty();
        };
    }

    private static Optional<String> refused(String reason) {
        return Optional.of("ERROR: External state backend is on for this workspace, but " + reason
                + ". Declare a backend such as gcs, s3 or azurerm, or turn the setting off.\n");
    }

    private static String type(File workingDirectory, Map<String, String> environment, ObjectMapper objectMapper)
            throws IOException {
        String dataDirectory = environment == null ? null : environment.get("TF_DATA_DIR");
        File data = new File(dataDirectory == null || dataDirectory.isBlank() ? ".terraform" : dataDirectory);
        File recorded = new File(data.isAbsolute() ? data : new File(workingDirectory, data.getPath()), "terraform.tfstate");
        return recorded.isFile() ? objectMapper.readTree(recorded).path("backend").path("type").asText("") : "";
    }
}
