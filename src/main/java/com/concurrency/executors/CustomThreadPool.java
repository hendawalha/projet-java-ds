package com.concurrency.executors;

import java.time.Duration;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Demonstration de Thread Pools personnalises
 * Montre differentes configurations et politiques de rejet
 */
public class CustomThreadPool {

    public static void runDemo() {
        System.out.println("--- Demonstration Custom Thread Pool ---\n");

        // Demo 1: Configuration basique
        System.out.println("1. Configuration Basique:");
        demonstrateBasicConfiguration();

        System.out.println("\n" + "=".repeat(50) + "\n");

        // Demo 2: Politiques de rejet
        System.out.println("2. Politiques de Rejet:");
        demonstrateRejectionPolicies();

        System.out.println("\n" + "=".repeat(50) + "\n");

        // Demo 3: Thread factory personnalise
        System.out.println("3. Thread Factory Personnalise:");
        demonstrateCustomThreadFactory();

        System.out.println("\n" + "=".repeat(50) + "\n");

        // Demo 4: Monitoring du pool
        System.out.println("4. Monitoring du Thread Pool:");
        demonstratePoolMonitoring();
    }

    /**
     * Demo 1: Configuration basique d'un ThreadPoolExecutor
     */
    private static void demonstrateBasicConfiguration() {
        System.out.println("Creation d'un pool personnalise:");
        System.out.println("  - Core pool size: 5");
        System.out.println("  - Max pool size: 10");
        System.out.println("  - Keep alive time: 60 secondes");
        System.out.println("  - Queue capacity: 20\n");

        ThreadPoolExecutor executor = new ThreadPoolExecutor(
                5,                              // corePoolSize
                10,                             // maximumPoolSize
                60L,                            // keepAliveTime
                TimeUnit.SECONDS,
                new LinkedBlockingQueue<>(20),  // workQueue
                new ThreadPoolExecutor.CallerRunsPolicy()
        );

        // Soumettre des taches
        for (int i = 0; i < 15; i++) {
            final int taskId = i;
            executor.execute(() -> {
                System.out.println("  Tache " + taskId +
                        " executee par " + Thread.currentThread().getName());
                sleep(500);
            });
        }

        shutdownAndAwait(executor);
    }

    /**
     * Demo 2: Differentes politiques de rejet
     */
    private static void demonstrateRejectionPolicies() {
        System.out.println("Test de differentes politiques de rejet:\n");

        // Policy 1: AbortPolicy (lance une exception)
        System.out.println("a) AbortPolicy (par defaut):");
        testRejectionPolicy(new ThreadPoolExecutor.AbortPolicy(), "AbortPolicy");

        System.out.println("\nb) CallerRunsPolicy (execute dans le thread appelant):");
        testRejectionPolicy(new ThreadPoolExecutor.CallerRunsPolicy(), "CallerRunsPolicy");

        System.out.println("\nc) DiscardPolicy (ignore silencieusement):");
        testRejectionPolicy(new ThreadPoolExecutor.DiscardPolicy(), "DiscardPolicy");

        System.out.println("\nd) DiscardOldestPolicy (supprime la plus ancienne):");
        testRejectionPolicy(new ThreadPoolExecutor.DiscardOldestPolicy(), "DiscardOldestPolicy");

        System.out.println("\ne) Custom Policy (logging):");
        testRejectionPolicy(new LoggingRejectionPolicy(), "CustomPolicy");
    }

    private static void testRejectionPolicy(RejectedExecutionHandler policy, String policyName) {
        ThreadPoolExecutor executor = new ThreadPoolExecutor(
                1, 1, 0L, TimeUnit.MILLISECONDS,
                new LinkedBlockingQueue<>(2),
                policy
        );

        try {
            // Soumettre plus de taches que la capacite
            for (int i = 0; i < 5; i++) {
                final int taskId = i;
                executor.execute(() -> {
                    System.out.println("    [" + policyName + "] Tache " + taskId + " en cours");
                    sleep(1000);
                });
            }
        } catch (RejectedExecutionException e) {
            System.out.println("    [" + policyName + "] Exception: " + e.getMessage());
        }

        shutdownAndAwait(executor);
    }

    /**
     * Demo 3: Thread Factory personnalise
     */
    private static void demonstrateCustomThreadFactory() {
        System.out.println("Creation d'un pool avec factory personnalise:\n");

        ThreadFactory customFactory = new CustomThreadFactory("Worker");

        ThreadPoolExecutor executor = new ThreadPoolExecutor(
                3, 3, 0L, TimeUnit.MILLISECONDS,
                new LinkedBlockingQueue<>(),
                customFactory
        );

        for (int i = 0; i < 10; i++) {
            final int taskId = i;
            executor.execute(() -> {
                System.out.println("  Tache " + taskId +
                        " executee par " + Thread.currentThread().getName() +
                        " (Priority: " + Thread.currentThread().getPriority() + ")");
                sleep(200);
            });
        }

        shutdownAndAwait(executor);
    }

    /**
     * Demo 4: Monitoring d'un thread pool
     */
    private static void demonstratePoolMonitoring() {
        System.out.println("Creation d'un pool avec monitoring:\n");

        ThreadPoolExecutor executor = new ThreadPoolExecutor(
                2, 5, 60L, TimeUnit.SECONDS,
                new LinkedBlockingQueue<>(10),
                new ThreadPoolExecutor.CallerRunsPolicy()  // ← CORRECTION ICI
        );

        // Thread de monitoring
        Thread monitor = new Thread(() -> {
            while (!executor.isTerminated()) {
                System.out.println("  Pool Status:");
                System.out.println("    - Active threads: " + executor.getActiveCount());
                System.out.println("    - Pool size: " + executor.getPoolSize());
                System.out.println("    - Core pool size: " + executor.getCorePoolSize());
                System.out.println("    - Largest pool size: " + executor.getLargestPoolSize());
                System.out.println("    - Task count: " + executor.getTaskCount());
                System.out.println("    - Completed tasks: " + executor.getCompletedTaskCount());
                System.out.println("    - Queue size: " + executor.getQueue().size());
                System.out.println();

                sleep(1000);
            }
        });
        monitor.start();

        // Soumettre des taches
        for (int i = 0; i < 20; i++) {
            final int taskId = i;
            executor.execute(() -> {
                System.out.println("    [Task " + taskId + "] Running");
                sleep(2000);
            });
            sleep(100); // Espacer les soumissions
        }

        shutdownAndAwait(executor);

        try {
            monitor.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        System.out.println("\nStatistiques finales:");
        System.out.println("  Total de taches executees: " + executor.getCompletedTaskCount());
        System.out.println("  Taille max du pool atteinte: " + executor.getLargestPoolSize());
    }

    // Classes utilitaires

    /**
     * Politique de rejet personnalisee avec logging
     */
    static class LoggingRejectionPolicy implements RejectedExecutionHandler {
        @Override
        public void rejectedExecution(Runnable r, ThreadPoolExecutor executor) {
            System.err.println("    [REJECTED] Tache rejetee!");
            System.err.println("    [REJECTED] Active threads: " + executor.getActiveCount());
            System.err.println("    [REJECTED] Queue size: " + executor.getQueue().size());
            // On pourrait envoyer a une queue externe, loguer dans un fichier, etc.
        }
    }

    /**
     * Thread Factory personnalise
     */
    static class CustomThreadFactory implements ThreadFactory {
        private final String namePrefix;
        private final AtomicInteger threadNumber = new AtomicInteger(1);
        private final ThreadGroup group;

        CustomThreadFactory(String namePrefix) {
            this.namePrefix = namePrefix;
            // Ne pas utiliser SecurityManager (déprécié). Utiliser le ThreadGroup courant.
            this.group = Thread.currentThread().getThreadGroup();
        }

        @Override
        public Thread newThread(Runnable r) {
            String threadName = namePrefix + "-" + threadNumber.getAndIncrement();
            Thread thread = new Thread(group, r, threadName);

            // S'assurer d'un état prévu (daemon / priority)
            if (thread.isDaemon())
                thread.setDaemon(false);
            if (thread.getPriority() != Thread.NORM_PRIORITY)
                thread.setPriority(Thread.NORM_PRIORITY);

            // Handler utile pour loguer exceptions non attrapées
            thread.setUncaughtExceptionHandler((t, e) -> {
                System.err.println("Uncaught exception in thread " + t.getName() + ": " + e);
                e.printStackTrace();
            });

            return thread;
        }
    }


    // Methodes utilitaires

    private static void sleep(int millis) {
        try {
            Thread.sleep(Duration.ofMillis(millis));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static void shutdownAndAwait(ExecutorService executor) {
        executor.shutdown();
        try {
            if (!executor.awaitTermination(10, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}