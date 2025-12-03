package com.concurrency.threads;

import java.time.Duration;
import java.util.concurrent.*;
import java.util.ArrayList;
import java.util.List;

public class VirtualThreadDemo {

    private static final int TASK_COUNT = 10_000;
    private static final Duration TASK_DURATION = Duration.ofMillis(100);

    public static void runDemo() throws InterruptedException {
        System.out.println("Création de " + TASK_COUNT + " virtual threads...");

        long startTime = System.currentTimeMillis();

        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {

            List<Future<TaskResult>> futures = new ArrayList<>();

            for (int i = 0; i < TASK_COUNT; i++) {
                final int taskId = i;

                Future<TaskResult> future = executor.submit(() -> {
                    return executeTask(taskId);
                });

                futures.add(future);
            }

            int successCount = 0;
            int failureCount = 0;

            for (Future<TaskResult> future : futures) {
                try {
                    TaskResult result = future.get();
                    if (result.isSuccess()) {
                        successCount++;
                    } else {
                        failureCount++;
                    }
                } catch (ExecutionException e) {
                    failureCount++;
                    System.err.println("Erreur: " + e.getMessage());
                }
            }

            long endTime = System.currentTimeMillis();
            long duration = endTime - startTime;

            System.out.println("\nResultats Virtual Threads:");
            System.out.println("   Taches totales: " + TASK_COUNT);
            System.out.println("   Succes: " + successCount);
            System.out.println("   Echecs: " + failureCount);
            System.out.println("   Duree totale: " + duration + " ms");
            System.out.println("   Taches/seconde: " + ((TASK_COUNT * 1000) / duration));
        }
    }

    private static TaskResult executeTask(int taskId) {
        long startTime = System.nanoTime();

        try {
            Thread.sleep(TASK_DURATION);

            long executionTime = (System.nanoTime() - startTime) / 1_000_000;

            return new TaskResult(
                    taskId,
                    Thread.currentThread().getName(),
                    executionTime,
                    true,
                    null
            );

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();

            return new TaskResult(
                    taskId,
                    Thread.currentThread().getName(),
                    0,
                    false,
                    e.getMessage()
            );
        }
    }

    public static class TaskResult {
        private final int taskId;
        private final String threadName;
        private final long executionTimeMs;
        private final boolean success;
        private final String errorMessage;

        public TaskResult(int taskId, String threadName, long executionTimeMs,
                          boolean success, String errorMessage) {
            this.taskId = taskId;
            this.threadName = threadName;
            this.executionTimeMs = executionTimeMs;
            this.success = success;
            this.errorMessage = errorMessage;
        }

        public int getTaskId() { return taskId; }
        public String getThreadName() { return threadName; }
        public long getExecutionTimeMs() { return executionTimeMs; }
        public boolean isSuccess() { return success; }
        public String getErrorMessage() { return errorMessage; }
    }
}