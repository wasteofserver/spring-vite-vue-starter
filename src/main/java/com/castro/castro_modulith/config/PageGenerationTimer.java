package com.castro.castro_modulith.config;

import java.util.Locale;

public class PageGenerationTimer {

    private final long startedAtNanos = System.nanoTime();

    @SuppressWarnings("unused")
    public String getElapsedMilliseconds() {
        double elapsedMilliseconds = (System.nanoTime() - startedAtNanos) / 1_000_000.0;
        return String.format(Locale.ROOT, "%.2f ms", elapsedMilliseconds);
    }

}
