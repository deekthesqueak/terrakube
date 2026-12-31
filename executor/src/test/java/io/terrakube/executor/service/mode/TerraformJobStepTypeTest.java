package io.terrakube.executor.service.mode;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TerraformJobStepTypeTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void readsAnExternalStateBackendFromTheStepType() throws Exception {
        TerraformJob job = objectMapper.readValue("{\"type\":\"terraformApply:externalState\"}", TerraformJob.class);

        assertEquals("terraformApply", job.getType());
        assertTrue(job.isExternalStateBackend());
    }

    @Test
    void aPlainStepTypeKeepsTheManagedBackend() throws Exception {
        TerraformJob job = objectMapper.readValue(
                "{\"type\":\"terraformApply\",\"externalStateBackend\":true}", TerraformJob.class);

        assertEquals("terraformApply", job.getType());
        assertFalse(job.isExternalStateBackend());
    }
}
