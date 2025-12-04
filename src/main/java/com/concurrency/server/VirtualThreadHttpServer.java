package com.concurrency.server;

import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.time.Duration;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Serveur HTTP utilisant Virtual Threads pour gérer les requêtes
 * Démontre la scalabilité des Virtual Threads pour I/O bloquant
 */
public class VirtualThreadHttpServer {

    private static final int PORT = 8080;
    private static final AtomicInteger requestCounter = new AtomicInteger(0);
    private static final AtomicInteger activeRequests = new AtomicInteger(0);

    public static void runDemo() {
        System.out.println("--- Demonstration Serveur HTTP avec Virtual Threads ---\n");

        System.out.println("Demarrage du serveur HTTP sur le port " + PORT + "...");
        System.out.println("Utilisation de Virtual Threads pour chaque requete\n");

        try {
            startServer();
        } catch (IOException e) {
            System.err.println("Erreur lors du demarrage du serveur: " + e.getMessage());
        }
    }

    public static void startServer() throws IOException {
        // Créer le serveur HTTP
        HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);

        // Utiliser Virtual Threads pour gérer les requêtes
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());

        // Route 1: Page d'accueil
        server.createContext("/", exchange -> {
            handleRequest(exchange, () -> {
                String response = """
                    <!DOCTYPE html>
                    <html>
                    <head>
                        <title>Virtual Thread Server</title>
                        <style>
                            body { font-family: Arial; margin: 40px; background: #f0f0f0; }
                            .container { background: white; padding: 30px; border-radius: 10px; }
                            h1 { color: #333; }
                            .endpoint { background: #e3f2fd; padding: 15px; margin: 10px 0; border-radius: 5px; }
                            .stats { background: #fff3e0; padding: 15px; margin: 20px 0; border-radius: 5px; }
                            code { background: #f5f5f5; padding: 5px; border-radius: 3px; }
                        </style>
                    </head>
                    <body>
                        <div class="container">
                            <h1>Serveur HTTP avec Virtual Threads</h1>
                            <div class="stats">
                                <h3>Statistiques:</h3>
                                <p>Requetes totales: """ + requestCounter.get() + """
                                </p>
                                <p>Requetes actives: """ + activeRequests.get() + """
                                </p>
                            </div>
                            
                            <h2>Endpoints Disponibles:</h2>
                            
                            <div class="endpoint">
                                <h3>GET /</h3>
                                <p>Page d'accueil (cette page)</p>
                            </div>
                            
                            <div class="endpoint">
                                <h3>GET /api/hello</h3>
                                <p>Retourne un message JSON simple</p>
                                <p><code>curl http://localhost:8080/api/hello</code></p>
                            </div>
                            
                            <div class="endpoint">
                                <h3>GET /api/slow?delay=1000</h3>
                                <p>Simule une requete lente (I/O bloquant)</p>
                                <p><code>curl http://localhost:8080/api/slow?delay=2000</code></p>
                            </div>
                            
                            <div class="endpoint">
                                <h3>GET /api/stats</h3>
                                <p>Retourne les statistiques du serveur en JSON</p>
                                <p><code>curl http://localhost:8080/api/stats</code></p>
                            </div>
                            
                            <div class="endpoint">
                                <h3>GET /api/cpu</h3>
                                <p>Simule un travail CPU intensif</p>
                                <p><code>curl http://localhost:8080/api/cpu</code></p>
                            </div>
                        </div>
                    </body>
                    </html>
                    """;

                sendResponse(exchange, 200, response, "text/html");
            });
        });

        // Route 2: Hello API
        server.createContext("/api/hello", exchange -> {
            handleRequest(exchange, () -> {
                String response = """
                    {
                        "message": "Hello from Virtual Thread!",
                        "thread": "%s",
                        "timestamp": %d
                    }
                    """.formatted(Thread.currentThread().getName(), System.currentTimeMillis());

                sendResponse(exchange, 200, response, "application/json");
            });
        });

        // Route 3: Slow API (simule I/O bloquant)
        server.createContext("/api/slow", exchange -> {
            handleRequest(exchange, () -> {
                String query = exchange.getRequestURI().getQuery();
                int delay = 1000; // Par défaut 1 seconde

                if (query != null && query.startsWith("delay=")) {
                    try {
                        delay = Integer.parseInt(query.substring(6));
                    } catch (NumberFormatException e) {
                        delay = 1000;
                    }
                }

                long start = System.currentTimeMillis();

                // Simuler une opération I/O bloquante (ex: appel DB, API externe)
                try {
                    Thread.sleep(Duration.ofMillis(delay));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }

                long duration = System.currentTimeMillis() - start;

                String response = """
                    {
                        "message": "Slow operation completed",
                        "requested_delay": %d,
                        "actual_duration": %d,
                        "thread": "%s"
                    }
                    """.formatted(delay, duration, Thread.currentThread().getName());

                sendResponse(exchange, 200, response, "application/json");
            });
        });

        // Route 4: Stats API
        server.createContext("/api/stats", exchange -> {
            handleRequest(exchange, () -> {
                Runtime runtime = Runtime.getRuntime();

                String response = """
                    {
                        "server": {
                            "total_requests": %d,
                            "active_requests": %d,
                            "available_processors": %d
                        },
                        "memory": {
                            "total_mb": %d,
                            "free_mb": %d,
                            "used_mb": %d,
                            "max_mb": %d
                        },
                        "thread_info": {
                            "current_thread": "%s",
                            "is_virtual": %b
                        }
                    }
                    """.formatted(
                        requestCounter.get(),
                        activeRequests.get(),
                        runtime.availableProcessors(),
                        runtime.totalMemory() / 1024 / 1024,
                        runtime.freeMemory() / 1024 / 1024,
                        (runtime.totalMemory() - runtime.freeMemory()) / 1024 / 1024,
                        runtime.maxMemory() / 1024 / 1024,
                        Thread.currentThread().getName(),
                        Thread.currentThread().isVirtual()
                );

                sendResponse(exchange, 200, response, "application/json");
            });
        });

        // Route 5: CPU intensive
        server.createContext("/api/cpu", exchange -> {
            handleRequest(exchange, () -> {
                long start = System.currentTimeMillis();

                // Calcul CPU intensif
                long result = 0;
                for (int i = 0; i < 10_000_000; i++) {
                    result += (long) Math.sqrt(i);
                }

                long duration = System.currentTimeMillis() - start;

                String response = """
                    {
                        "message": "CPU intensive operation completed",
                        "result": %d,
                        "duration_ms": %d,
                        "thread": "%s"
                    }
                    """.formatted(result, duration, Thread.currentThread().getName());

                sendResponse(exchange, 200, response, "application/json");
            });
        });

        // Démarrer le serveur
        server.start();

        System.out.println("Serveur demarre avec succes!");
        System.out.println("Visitez: http://localhost:" + PORT);
        System.out.println("\nEndpoints disponibles:");
        System.out.println("  - http://localhost:" + PORT + "/");
        System.out.println("  - http://localhost:" + PORT + "/api/hello");
        System.out.println("  - http://localhost:" + PORT + "/api/slow?delay=2000");
        System.out.println("  - http://localhost:" + PORT + "/api/stats");
        System.out.println("  - http://localhost:" + PORT + "/api/cpu");
        System.out.println("\nAppuyez sur Entree pour arreter le serveur...");

        // Attendre que l'utilisateur appuie sur Entrée
        try {
            System.in.read();
        } catch (IOException e) {
            // Ignorer
        }

        // Arrêter le serveur
        server.stop(0);
        System.out.println("\nServeur arrete.");
    }

    /**
     * Gère une requête HTTP avec comptage et gestion d'erreurs
     */
    private static void handleRequest(HttpExchange exchange, RequestHandler handler) {
        int requestId = requestCounter.incrementAndGet();
        activeRequests.incrementAndGet();

        long start = System.currentTimeMillis();

        try {
            System.out.println("[Request #" + requestId + "] " +
                    exchange.getRequestMethod() + " " +
                    exchange.getRequestURI() +
                    " - Thread: " + Thread.currentThread().getName());

            handler.handle();

            long duration = System.currentTimeMillis() - start;
            System.out.println("[Request #" + requestId + "] Completed in " + duration + "ms");

        } catch (Exception e) {
            System.err.println("[Request #" + requestId + "] Error: " + e.getMessage());
            try {
                String errorResponse = """
                    {
                        "error": "%s",
                        "message": "%s"
                    }
                    """.formatted("Internal Server Error", e.getMessage());
                sendResponse(exchange, 500, errorResponse, "application/json");
            } catch (IOException ex) {
                // Ignorer
            }
        } finally {
            activeRequests.decrementAndGet();
        }
    }

    /**
     * Envoie une réponse HTTP
     */
    private static void sendResponse(HttpExchange exchange, int statusCode,
                                     String response, String contentType) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", contentType + "; charset=UTF-8");
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");

        byte[] responseBytes = response.getBytes("UTF-8");
        exchange.sendResponseHeaders(statusCode, responseBytes.length);

        try (OutputStream os = exchange.getResponseBody()) {
            os.write(responseBytes);
        }
    }

    /**
     * Interface fonctionnelle pour les handlers
     */
    @FunctionalInterface
    private interface RequestHandler {
        void handle() throws Exception;
    }
}