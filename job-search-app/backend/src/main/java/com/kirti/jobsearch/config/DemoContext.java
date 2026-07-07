package com.kirti.jobsearch.config;

/**
 * Holds the per-request Demo Mode flag. When Demo Mode is on, every read and
 * write is scoped to the seeded demo dataset (rows with demo = true), so the
 * app can be shown in interviews without exposing the owner's real pipeline.
 */
public final class DemoContext {

    private static final ThreadLocal<Boolean> DEMO = ThreadLocal.withInitial(() -> false);

    private DemoContext() {
    }

    public static boolean isDemo() {
        return DEMO.get();
    }

    public static void setDemo(boolean demo) {
        DEMO.set(demo);
    }

    public static void clear() {
        DEMO.remove();
    }
}
