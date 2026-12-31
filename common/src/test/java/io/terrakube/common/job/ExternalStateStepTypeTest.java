package io.terrakube.common.job;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExternalStateStepTypeTest {

    @ParameterizedTest
    @ValueSource(strings = {"terraformPlan", "terraformPlanDestroy", "terraformApply", "terraformDestroy"})
    void marksEveryStepThatUsesAStateBackend(String type) {
        String sent = ExternalStateStepType.of(type);

        assertNotEquals(type, sent);
        assertTrue(ExternalStateStepType.matches(sent));
        assertEquals(type, ExternalStateStepType.plain(sent));
    }

    @ParameterizedTest
    @ValueSource(strings = {"customScripts", "approval", "policyEvaluation"})
    void leavesOtherStepsAlone(String type) {
        assertEquals(type, ExternalStateStepType.of(type));
        assertFalse(ExternalStateStepType.matches(type));
        assertEquals(type, ExternalStateStepType.plain(type));
    }

    @Test
    void acceptsAMissingType() {
        assertNull(ExternalStateStepType.of(null));
        assertFalse(ExternalStateStepType.matches(null));
        assertNull(ExternalStateStepType.plain(null));
    }
}
