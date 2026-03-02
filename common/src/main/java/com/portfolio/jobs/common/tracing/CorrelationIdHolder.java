package com.portfolio.jobs.common.tracing;

import java.util.UUID;

import org.slf4j.MDC;

public final class CorrelationIdHolder {
    private static final String MDC_KEY = "correlationId";

    private CorrelationIdHolder() {
    }

    public static String getOrCreate() {
        String current = MDC.get(MDC_KEY);
        if (current != null && !current.isBlank()) {
            return current;
        }
        String generated = UUID.randomUUID().toString();
        MDC.put(MDC_KEY, generated);
        return generated;
    }

    public static void set(String correlationId) {
        MDC.put(MDC_KEY, correlationId);
    }

    public static String get() {
        return MDC.get(MDC_KEY);
    }

    public static void clear() {
        MDC.remove(MDC_KEY);
    }
}
