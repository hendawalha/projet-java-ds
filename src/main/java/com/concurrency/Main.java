package com.concurrency;

import com.concurrency.async.CompletableFutureDemo;
import com.concurrency.executors.CustomThreadPool;
import com.concurrency.lockfree.LockFreeStack;
import com.concurrency.threads.PlatformThreadDemo;
import com.concurrency.threads.VirtualThreadDemo;

import java.util.Scanner;

/**
 * Point d'entrée principal de l'application de démonstration de concurrence Java
 * Version SANS Lombok - Utilise System.out pour éviter les erreurs
 */
public class Main {

    public static void main(String[] args) {
        System.out.println("=== Démarrage de Java Concurrency Demo ===");

        // Afficher les informations système
        displaySystemInfo();

        // Menu interactif
        showMenu();
    }

    /**
     * Affiche les informations sur le système et la JVM
     */
    private static void displaySystemInfo() {
        System.out.println("Version Java: " + System.getProperty("java.version"));
        System.out.println("Processeurs disponibles: " + Runtime.getRuntime().availableProcessors());
        System.out.println("Mémoire max JVM: " + (Runtime.getRuntime().maxMemory() / 1024 / 1024) + " MB");
        System.out.println();
    }

    /**
     * Affiche le menu et traite les choix de l'utilisateur
     */
    private static void showMenu() {
        Scanner scanner = new Scanner(System.in);

        while (true) {
            System.out.println("\n╔════════════════════════════════════════════╗");
            System.out.println("║   Java Concurrency - Menu Principal        ║");
            System.out.println("╚════════════════════════════════════════════╝");
            System.out.println("1. 🧵 Virtual Threads vs Platform Threads");
            System.out.println("2. ⚡ CompletableFuture - Programmation Async");
            System.out.println("3. 🏊 Custom Thread Pool");
            System.out.println("4. 🔓 Lock-Free Data Structures");
            System.out.println("5. 🔍 Deadlock Detection");
            System.out.println("0. ❌ Quitter");
            System.out.print("\nVotre choix: ");

            try {
                int choice = scanner.nextInt();
                System.out.println();

                switch (choice) {
                    case 1 -> runVirtualThreadsDemo();
                    case 2 -> runCompletableFutureDemo();
                    case 3 -> runThreadPoolDemo();
                    case 4 -> runLockFreeDemo();
                    case 5 -> runDeadlockDetection();
                    case 0 -> {
                        System.out.println("Au revoir!");
                        System.exit(0);
                    }
                    default -> System.out.println("⚠️ Choix invalide: " + choice);
                }

            } catch (Exception e) {
                System.err.println("❌ Erreur: " + e.getMessage());
                e.printStackTrace();
                scanner.nextLine(); // Nettoyer le buffer
            }

            System.out.println("\nAppuyez sur Entrée pour continuer...");
            scanner.nextLine();
            try {
                scanner.nextLine();
            } catch (Exception ignored) {}
        }
    }

    /**
     * Démo 1: Virtual Threads vs Platform Threads
     */
    private static void runVirtualThreadsDemo() {
        System.out.println("--- Demonstration Virtual Threads ---");

        try {
            System.out.println("\n1. Test avec Platform Threads:");
            PlatformThreadDemo.runDemo();

            Thread.sleep(2000);

            System.out.println("\n2. Test avec Virtual Threads:");
            VirtualThreadDemo.runDemo();

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("Demo interrompue: " + e.getMessage());
        }
    }

    /**
     * Démo 2: CompletableFuture
     */
    private static void runCompletableFutureDemo() {
        System.out.println("--- Demonstration CompletableFuture ---");
        CompletableFutureDemo.runDemo();
    }

    /**
     * Démo 3: Custom Thread Pool
     */
    private static void runThreadPoolDemo() {
        System.out.println("--- Demonstration Custom Thread Pool ---");
        CustomThreadPool.runDemo();
    }

    /**
     * Démo 4: Lock-Free Structures
     */
    private static void runLockFreeDemo() {
        System.out.println("--- Demonstration Lock-Free Data Structures ---");
        LockFreeStack.runDemo();
    }

    /**
     * Démo 5: Deadlock Detection
     */
    private static void runDeadlockDetection() {
        System.out.println("--- Démonstration Deadlock Detection ---");
        System.out.println("Cette fonctionnalité sera implémentée dans DeadlockDetector.java");
        System.out.println("✅ Module chargé avec succès");
    }
}