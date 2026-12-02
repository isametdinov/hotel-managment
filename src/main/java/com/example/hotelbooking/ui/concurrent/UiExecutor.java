package com.example.hotelbooking.ui.concurrent;

import javafx.application.Platform;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/**
 * Runs database work off the JavaFX Application Thread and delivers the outcome
 * back on it.
 * <p>
 * The pool is small and fixed because SQLite serializes writes anyway; it is shut
 * down when the application stops. No screen creates threads of its own.
 */
public final class UiExecutor implements AutoCloseable {

    private static final Logger LOG = LoggerFactory.getLogger(UiExecutor.class);

    private final ExecutorService executor;

    public UiExecutor(int threads) {
        if (threads < 1) {
            throw new IllegalArgumentException("At least one worker thread is required.");
        }
        AtomicInteger counter = new AtomicInteger();
        ThreadFactory threadFactory = runnable -> {
            Thread thread = new Thread(runnable, "hotel-db-" + counter.incrementAndGet());
            thread.setDaemon(true);
            return thread;
        };
        this.executor = Executors.newFixedThreadPool(threads, threadFactory);
    }

    public <T> void submit(Callable<T> work, Consumer<T> onSuccess, Consumer<Throwable> onFailure) {
        Objects.requireNonNull(work, "work must not be null");
        Objects.requireNonNull(onSuccess, "onSuccess must not be null");
        Objects.requireNonNull(onFailure, "onFailure must not be null");

        try {
            executor.submit(() -> {
                try {
                    T value = work.call();
                    Platform.runLater(() -> onSuccess.accept(value));
                } catch (Exception failure) {
                    Platform.runLater(() -> onFailure.accept(failure));
                }
            });
        } catch (RejectedExecutionException rejected) {
            LOG.warn("Background work was rejected because the application is shutting down.", rejected);
            Platform.runLater(() -> onFailure.accept(rejected));
        }
    }

    @Override
    public void close() {
        executor.shutdownNow();
    }
}
