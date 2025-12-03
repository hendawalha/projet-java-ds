package com.concurrency.async;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.List;
import java.util.ArrayList;
import java.util.Random;

/**
 * Demonstration de CompletableFuture pour la programmation asynchrone
 * Simule un pipeline de traitement: Fetch -> Process -> Save
 */
public class CompletableFutureDemo {

    private static final Random random = new Random();

    public static void runDemo() {
        System.out.println("--- Demonstration CompletableFuture ---\n");

        // Demo 1: Pipeline simple
        System.out.println("1. Pipeline Asynchrone Simple:");
        demonstrateSimplePipeline();

        System.out.println("\n" + "=".repeat(50) + "\n");

        // Demo 2: Combiner plusieurs taches
        System.out.println("2. Combiner Plusieurs Taches:");
        demonstrateCombiningTasks();

        System.out.println("\n" + "=".repeat(50) + "\n");

        // Demo 3: Gestion des erreurs
        System.out.println("3. Gestion des Erreurs:");
        demonstrateErrorHandling();

        System.out.println("\n" + "=".repeat(50) + "\n");

        // Demo 4: Execution parallele
        System.out.println("4. Execution Parallele:");
        demonstrateParallelExecution();
    }

    /**
     * Demo 1: Pipeline simple asynchrone
     */
    private static void demonstrateSimplePipeline() {
        System.out.println("Demarrage du pipeline...");

        CompletableFuture<String> pipeline = CompletableFuture
                .supplyAsync(() -> {
                    System.out.println("[1] Fetching data... (thread: " +
                            Thread.currentThread().getName() + ")");
                    sleep(1000);
                    return "RAW_DATA_12345";
                })
                .thenApplyAsync(data -> {
                    System.out.println("[2] Processing data: " + data +
                            " (thread: " + Thread.currentThread().getName() + ")");
                    sleep(1000);
                    return data.toLowerCase().replace("raw_", "processed_");
                })
                .thenApplyAsync(result -> {
                    System.out.println("[3] Saving result: " + result +
                            " (thread: " + Thread.currentThread().getName() + ")");
                    sleep(500);
                    return "SAVED: " + result;
                });

        try {
            String finalResult = pipeline.get();
            System.out.println("\nResultat final: " + finalResult);
        } catch (InterruptedException | ExecutionException e) {
            System.err.println("Erreur: " + e.getMessage());
        }
    }

    /**
     * Demo 2: Combiner plusieurs taches independantes
     */
    private static void demonstrateCombiningTasks() {
        System.out.println("Lancement de 3 taches en parallele...\n");

        // Tache 1: Recuperer utilisateur
        CompletableFuture<User> userFuture = CompletableFuture.supplyAsync(() -> {
            System.out.println("[Task 1] Fetching user...");
            sleep(1000);
            return new User("Alice", 30);
        });

        // Tache 2: Recuperer produits
        CompletableFuture<List<String>> productsFuture = CompletableFuture.supplyAsync(() -> {
            System.out.println("[Task 2] Fetching products...");
            sleep(800);
            return List.of("Laptop", "Mouse", "Keyboard");
        });

        // Tache 3: Calculer prix
        CompletableFuture<Double> priceFuture = CompletableFuture.supplyAsync(() -> {
            System.out.println("[Task 3] Calculating price...");
            sleep(600);
            return 1299.99;
        });

        // Combiner toutes les taches
        CompletableFuture<OrderSummary> combinedFuture = CompletableFuture
                .allOf(userFuture, productsFuture, priceFuture)
                .thenApply(v -> {
                    try {
                        User user = userFuture.get();
                        List<String> products = productsFuture.get();
                        Double price = priceFuture.get();

                        return new OrderSummary(user, products, price);
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                });

        try {
            OrderSummary summary = combinedFuture.get();
            System.out.println("\nCommande complete:");
            System.out.println("  Client: " + summary.user.name);
            System.out.println("  Produits: " + summary.products);
            System.out.println("  Prix total: $" + summary.totalPrice);
        } catch (InterruptedException | ExecutionException e) {
            System.err.println("Erreur: " + e.getMessage());
        }
    }

    /**
     * Demo 3: Gestion des erreurs avec exceptionally()
     */
    private static void demonstrateErrorHandling() {
        CompletableFuture<String> futureWithError = CompletableFuture
                .supplyAsync(() -> {
                    System.out.println("Tentative de traitement...");
                    sleep(500);

                    // Simuler une erreur aleatoire
                    if (random.nextBoolean()) {
                        throw new RuntimeException("Erreur simulee!");
                    }
                    return "SUCCESS";
                })
                .exceptionally(ex -> {
                    System.err.println("Exception attrapee: " + ex.getMessage());
                    return "FALLBACK_VALUE";
                })
                .thenApply(result -> {
                    System.out.println("Resultat final: " + result);
                    return result;
                });

        try {
            futureWithError.get();
        } catch (InterruptedException | ExecutionException e) {
            System.err.println("Erreur: " + e.getMessage());
        }
    }

    /**
     * Demo 4: Execution parallele de multiples taches
     */
    private static void demonstrateParallelExecution() {
        List<String> urls = List.of(
                "https://api1.example.com",
                "https://api2.example.com",
                "https://api3.example.com",
                "https://api4.example.com",
                "https://api5.example.com"
        );

        System.out.println("Appel de " + urls.size() + " APIs en parallele...\n");

        long startTime = System.currentTimeMillis();

        // Creer un CompletableFuture pour chaque URL
        List<CompletableFuture<ApiResponse>> futures = new ArrayList<>();

        for (String url : urls) {
            CompletableFuture<ApiResponse> future = CompletableFuture.supplyAsync(() -> {
                return callApi(url);
            });
            futures.add(future);
        }

        // Attendre que toutes les taches se terminent
        CompletableFuture<Void> allFutures = CompletableFuture.allOf(
                futures.toArray(new CompletableFuture[0])
        );

        try {
            allFutures.get();

            // Collecter les resultats
            System.out.println("\nResultats:");
            for (CompletableFuture<ApiResponse> future : futures) {
                ApiResponse response = future.get();
                System.out.println("  " + response.url + " -> " +
                        response.status + " (" + response.responseTime + "ms)");
            }

            long totalTime = System.currentTimeMillis() - startTime;
            System.out.println("\nTemps total: " + totalTime + "ms");
            System.out.println("(En sequentiel, ca aurait pris ~2500ms)");

        } catch (InterruptedException | ExecutionException e) {
            System.err.println("Erreur: " + e.getMessage());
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

    private static ApiResponse callApi(String url) {
        int delay = 300 + random.nextInt(200);
        sleep(delay);

        String status = random.nextDouble() > 0.1 ? "200 OK" : "500 ERROR";

        System.out.println("  [API] " + url + " responded in " + delay + "ms");

        return new ApiResponse(url, status, delay);
    }

    // Classes internes

    static class User {
        final String name;
        final int age;

        User(String name, int age) {
            this.name = name;
            this.age = age;
        }
    }

    static class OrderSummary {
        final User user;
        final List<String> products;
        final double totalPrice;

        OrderSummary(User user, List<String> products, double totalPrice) {
            this.user = user;
            this.products = products;
            this.totalPrice = totalPrice;
        }
    }

    static class ApiResponse {
        final String url;
        final String status;
        final int responseTime;

        ApiResponse(String url, String status, int responseTime) {
            this.url = url;
            this.status = status;
            this.responseTime = responseTime;
        }
    }
}