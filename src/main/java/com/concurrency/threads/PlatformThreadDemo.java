package com.concurrency.threads;

import java.time.Duration;
import java.util.concurrent.*;
import java.util.ArrayList;
import java.util.List;

public class PlatformThreadDemo {

    private static final int TASK_COUNT = 1_000;
    private static final int THREAD_POOL_SIZE = 200;
    private static final Duration TASK_DURATION = Duration.ofMillis(100);

    public static void runDemo() throws InterruptedException {
        System.out.println("Creation d'un thread pool avec " + THREAD_POOL_SIZE + " threads platform...");

        long startTime = System.currentTimeMillis();

        ExecutorService executor = Executors.newFixedThreadPool(THREAD_POOL_SIZE);

        try {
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

            System.out.println("\nResultats Platform Threads:");
            System.out.println("   Taches totales: " + TASK_COUNT);
            System.out.println("   Threads du pool: " + THREAD_POOL_SIZE);
            System.out.println("   Succes: " + successCount);
            System.out.println("   Echecs: " + failureCount);
            System.out.println("   Duree totale: " + duration + " ms");
            System.out.println("   Taches/seconde: " + ((TASK_COUNT * 1000) / duration));

        } finally {
            executor.shutdown();
            if (!executor.awaitTermination(60, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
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