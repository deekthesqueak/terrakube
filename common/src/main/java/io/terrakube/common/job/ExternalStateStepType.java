package io.terrakube.common.job;

import java.util.Set;

/**
 * Step type of a workspace with an external state backend, such as {@code terraformPlan:externalState}.
 * Sent as the type because an older executor ignores an unknown field and would plan against an empty state,
 * but fails an unknown type without running it.
 */
public final class ExternalStateStepType {

    private static final String SUFFIX = ":externalState";
    private static final Set<String> TYPES_WITH_STATE =
            Set.of("terraformPlan", "terraformPlanDestroy", "terraformApply", "terraformDestroy");

    private ExternalStateStepType() {
    }

    public static String of(String type) {
        return type != null && TYPES_WITH_STATE.contains(type) ? type + SUFFIX : type;
    }

    public static boolean matches(String type) {
        return type != null && type.endsWith(SUFFIX);
    }

    public static String plain(String type) {
        return matches(type) ? type.substring(0, type.length() - SUFFIX.length()) : type;
    }
}
