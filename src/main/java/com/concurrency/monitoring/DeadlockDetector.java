package com.concurrency.monitoring;

import java.lang.management.ManagementFactory;
import java.lang.management.ThreadInfo;
import java.lang.management.ThreadMXBean;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.concurrent.*;

/**
 * DeadlockDetector - version qui affiche les vraies valeurs (IDs, locks, traces courtes)
 * Format lisible similaire au modèle demandé.
 */
public class DeadlockDetector {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

    public static void runDemo() {
        System.out.println("--- Demonstration Deadlock Detection ---\n");

        // 1) Simulation d'un deadlock pour la démonstration
        demonstrateDeadlock();

        System.out.println("\n==================================================\n");

        // 2) Monitoring continu (10s)
        continuousMonitoring(10, 2);
    }

    private static void demonstrateDeadlock() {
        System.out.println("1. Simulation d'un Deadlock:");
        System.out.println("Creation de 2 threads qui vont causer un deadlock...\n");

        final Object lock1 = new Object();
        final Object lock2 = new Object();

        Thread t1 = new Thread(() -> {
            synchronized (lock1) {
                System.out.println("Thread 1: Lock 1 acquis");
                sleepMillis(100);
                System.out.println("Thread 1: Attente du Lock 2...");
                synchronized (lock2) {
                    System.out.println("Thread 1: Lock 2 acquis (impossible)");
                }
            }
        }, "DeadlockThread-1");

        Thread t2 = new Thread(() -> {
            synchronized (lock2) {
                System.out.println("Thread 2: Lock 2 acquis");
                sleepMillis(100);
                System.out.println("Thread 2: Attente du Lock 1...");
                synchronized (lock1) {
                    System.out.println("Thread 2: Lock 1 acquis (impossible)");
                }
            }
        }, "DeadlockThread-2");

        t1.start();
        t2.start();

        // laisser le deadlock se produire
        sleepMillis(500);

        System.out.println("\nDetection de deadlock...\n");
        detectAndPrintDeadlocks();
    }

    /**
     * Détecte les deadlocks via ThreadMXBean et imprime un rapport formaté (vraies valeurs).
     */
    private static void detectAndPrintDeadlocks() {
        ThreadMXBean mxBean = ManagementFactory.getThreadMXBean();

        // findDeadlockedThreads() trouve les locks monitors et ownable synchronizers
        long[] deadlockedIds = mxBean.findDeadlockedThreads();

        if (deadlockedIds == null || deadlockedIds.length == 0) {
            System.out.println("Aucun deadlock detecte.");
            return;
        }

        System.out.println("!!! DEADLOCK DETECTE !!!");
        System.out.println("Nombre de threads en deadlock: " + deadlockedIds.length + "\n");

        // Récupérer les infos avec profondeur limitée pour rester lisible
        ThreadInfo[] infos = mxBean.getThreadInfo(deadlockedIds, 5);

        for (ThreadInfo info : infos) {
            System.out.println("Thread: " + info.getThreadName());
            System.out.println("  ID: " + info.getThreadId());
            System.out.println("  State: " + info.getThreadState());
            System.out.println("  Blocked time: " + info.getBlockedTime() + " ms");
            System.out.println("  Blocked count: " + info.getBlockedCount());
            System.out.println("  Waited time: " + info.getWaitedTime() + " ms");
            System.out.println("  Waited count: " + info.getWaitedCount());
            System.out.println("  Waiting on lock: " + info.getLockName());
            System.out.println("  Lock owned by: " + (info.getLockOwnerName() != null ? info.getLockOwnerName() : "Unknown")
                    + " (ID: " + info.getLockOwnerId() + ")");
            System.out.println("  Stack trace:");
            Arrays.stream(info.getStackTrace())
                    .limit(5) // afficher seulement jusqu'à 5 lignes pour lisibilité
                    .map(ste -> "    at " + ste.toString())
                    .forEach(System.out::println);
            System.out.println();
        }
    }

    /**
     * Monitoring périodique : imprime un statut "OK" si aucun deadlock, sinon affiche le rapport (vraies valeurs).
     * durationSeconds : durée totale du monitoring
     * intervalSeconds : intervalle entre vérifications
     */
    private static void continuousMonitoring(int durationSeconds, int intervalSeconds) {
        System.out.println("2. Monitoring Continu:");
        System.out.println("Demarrage du monitoring continu (" + durationSeconds + " secondes)...\n");

        ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "DeadlockMonitor");
            t.setDaemon(true);
            return t;
        });

        final Runnable check = () -> {
            String now = LocalTime.now().format(TIME_FMT);
            ThreadMXBean mxBean = ManagementFactory.getThreadMXBean();
            long[] deadlocked = mxBean.findDeadlockedThreads();
            int active = Thread.activeCount();

            if (deadlocked == null || deadlocked.length == 0) {
                System.out.println("[" + now + "] Verification...");
                System.out.println("  Status: OK - Aucun deadlock");
                System.out.println("  Threads actifs: " + active + "\n");

                // Impression d'exemples de workers (tu peux adapter pour refléter l'état réel de ton app)
                System.out.println("    [Worker-0] Travail en cours...");
                System.out.println("    [Worker-1] Travail en cours...");
                System.out.println("    [Worker-2] Travail en cours...");
                System.out.println("    ...\n");
            } else {
                System.out.println("[" + now + "] Verification...");
                System.out.println("  !!! DEADLOCK DETECTE !!!");
                System.out.println("  Nombre de threads en deadlock: " + deadlocked.length + "\n");
                ThreadInfo[] infos = mxBean.getThreadInfo(deadlocked, 5);
                for (ThreadInfo info : infos) {
                    System.out.println("Thread: " + info.getThreadName());
                    System.out.println("  ID: " + info.getThreadId());
                    System.out.println("  State: " + info.getThreadState());
                    System.out.println("  Waiting on lock: " + info.getLockName());
                    System.out.println("  Lock owned by: " + (info.getLockOwnerName() != null ? info.getLockOwnerName() : "Unknown")
                            + " (ID: " + info.getLockOwnerId() + ")");
                    System.out.println("  Stack trace (short):");
                    Arrays.stream(info.getStackTrace()).limit(3).forEach(ste -> System.out.println("    at " + ste.toString()));
                    System.out.println();
                }
            }
        };

        final ScheduledFuture<?> handle = scheduler.scheduleAtFixedRate(check, 0, intervalSeconds, TimeUnit.SECONDS);

        // arrêter après durationSeconds
        scheduler.schedule(() -> {
            handle.cancel(false);
            scheduler.shutdown();
            System.out.println("Monitoring termine.\n");
        }, durationSeconds, TimeUnit.SECONDS);

        // attendre proprement la fin du scheduler (bloquant ici pour la démo)
        try {
            scheduler.awaitTermination(durationSeconds + 2L, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static void sleepMillis(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        }
    }
}
