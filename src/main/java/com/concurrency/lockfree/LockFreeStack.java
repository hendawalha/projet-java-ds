package com.concurrency.lockfree;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.Collections;
import java.util.Stack;

/**
 * Implementation d'une Stack lock-free utilisant CAS (Compare-And-Swap)
 * Compare avec une Stack synchronisee traditionnelle
 */
public class LockFreeStack<T> {

    private final AtomicReference<Node<T>> head = new AtomicReference<>();
    private final AtomicInteger size = new AtomicInteger(0);

    private static class Node<T> {
        final T value;
        Node<T> next;

        Node(T value, Node<T> next) {
            this.value = value;
            this.next = next;
        }
    }

    /**
     * Push un element (operation lock-free avec CAS)
     */
    public void push(T value) {
        Node<T> newHead = new Node<>(value, null);
        Node<T> oldHead;

        do {
            oldHead = head.get();
            newHead.next = oldHead;
        } while (!head.compareAndSet(oldHead, newHead));

        size.incrementAndGet();
    }

    /**
     * Pop un element (operation lock-free avec CAS)
     */
    public T pop() {
        Node<T> oldHead;
        Node<T> newHead;

        do {
            oldHead = head.get();
            if (oldHead == null) {
                return null;
            }
            newHead = oldHead.next;
        } while (!head.compareAndSet(oldHead, newHead));

        size.decrementAndGet();
        return oldHead.value;
    }

    /**
     * Retourne la taille actuelle
     */
    public int size() {
        return size.get();
    }

    /**
     * Verifie si la stack est vide
     */
    public boolean isEmpty() {
        return head.get() == null;
    }

    // ===== DEMONSTRATION =====

    public static void runDemo() {
        System.out.println("--- Demonstration Lock-Free Data Structures ---\n");

        System.out.println("1. Test Fonctionnel:");
        demonstrateFunctionality();

        System.out.println("\n" + "=".repeat(50) + "\n");

        System.out.println("2. Test Concurrent:");
        demonstrateConcurrency();

        System.out.println("\n" + "=".repeat(50) + "\n");

        System.out.println("3. Benchmark: Lock-Free vs Synchronized:");
        runBenchmark();
    }

    /**
     * Demo 1: Fonctionnalite de base
     */
    private static void demonstrateFunctionality() {
        LockFreeStack<String> stack = new LockFreeStack<>();

        System.out.println("Push 5 elements:");
        for (int i = 1; i <= 5; i++) {
            String item = "Item-" + i;
            stack.push(item);
            System.out.println("  Pushed: " + item + " (size: " + stack.size() + ")");
        }

        System.out.println("\nPop 3 elements:");
        for (int i = 0; i < 3; i++) {
            String item = stack.pop();
            System.out.println("  Popped: " + item + " (size: " + stack.size() + ")");
        }

        System.out.println("\nStack finale - taille: " + stack.size());
    }

    /**
     * Demo 2: Test concurrent avec plusieurs threads
     */
    private static void demonstrateConcurrency() {
        LockFreeStack<Integer> stack = new LockFreeStack<>();
        int numThreads = 4;
        int operationsPerThread = 1000;

        System.out.println("Lancement de " + numThreads + " threads");
        System.out.println("Chaque thread fait " + operationsPerThread + " push/pop\n");

        List<Thread> threads = new ArrayList<>();
        AtomicInteger totalPushed = new AtomicInteger(0);
        AtomicInteger totalPopped = new AtomicInteger(0);

        // Creer les threads
        for (int t = 0; t < numThreads; t++) {
            final int threadId = t;
            Thread thread = Thread.ofVirtual().start(() -> {
                // Push
                for (int i = 0; i < operationsPerThread; i++) {
                    stack.push(threadId * 10000 + i);
                    totalPushed.incrementAndGet();
                }

                // Pop
                for (int i = 0; i < operationsPerThread; i++) {
                    Integer value = stack.pop();
                    if (value != null) {
                        totalPopped.incrementAndGet();
                    }
                }
            });
            threads.add(thread);
        }

        // Attendre la fin
        threads.forEach(t -> {
            try {
                t.join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });

        System.out.println("Resultats:");
        System.out.println("  Total pushed: " + totalPushed.get());
        System.out.println("  Total popped: " + totalPopped.get());
        System.out.println("  Elements restants dans la stack: " + stack.size());
        System.out.println("  Test reussi: " + (totalPushed.get() == totalPopped.get() + stack.size()));
    }

    /**
     * Demo 3: Benchmark Lock-Free vs Synchronized
     */
    private static void runBenchmark() {
        int numThreads = 8;
        int operationsPerThread = 10000;

        System.out.println("Configuration:");
        System.out.println("  Threads: " + numThreads);
        System.out.println("  Operations par thread: " + operationsPerThread);
        System.out.println("  Total operations: " + (numThreads * operationsPerThread * 2) + "\n");

        // Test Lock-Free Stack
        long lockFreeTime = benchmarkLockFreeStack(numThreads, operationsPerThread);

        // Test Synchronized Stack
        long synchronizedTime = benchmarkSynchronizedStack(numThreads, operationsPerThread);

        // Resultats
        System.out.println("\nResultats:");
        System.out.println("  Lock-Free Stack: " + lockFreeTime + " ms");
        System.out.println("  Synchronized Stack: " + synchronizedTime + " ms");
        System.out.println("  Speedup: " + String.format("%.2fx",
                (double) synchronizedTime / lockFreeTime));

        if (lockFreeTime < synchronizedTime) {
            System.out.println("  Gagnant: Lock-Free Stack!");
        } else {
            System.out.println("  Gagnant: Synchronized Stack!");
        }
    }

    private static long benchmarkLockFreeStack(int numThreads, int opsPerThread) {
        System.out.println("Test 1: Lock-Free Stack...");
        LockFreeStack<Integer> stack = new LockFreeStack<>();

        long startTime = System.currentTimeMillis();

        List<Thread> threads = new ArrayList<>();
        for (int t = 0; t < numThreads; t++) {
            final int threadId = t;
            Thread thread = Thread.ofVirtual().start(() -> {
                for (int i = 0; i < opsPerThread; i++) {
                    stack.push(threadId * 10000 + i);
                }
                for (int i = 0; i < opsPerThread; i++) {
                    stack.pop();
                }
            });
            threads.add(thread);
        }

        threads.forEach(t -> {
            try {
                t.join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });

        long duration = System.currentTimeMillis() - startTime;
        System.out.println("  Termine en " + duration + " ms");

        return duration;
    }

    private static long benchmarkSynchronizedStack(int numThreads, int opsPerThread) {
        System.out.println("\nTest 2: Synchronized Stack...");
        Stack<Integer> stack = new Stack<>();
        Object lock = new Object();

        long startTime = System.currentTimeMillis();

        List<Thread> threads = new ArrayList<>();
        for (int t = 0; t < numThreads; t++) {
            final int threadId = t;
            Thread thread = Thread.ofVirtual().start(() -> {
                for (int i = 0; i < opsPerThread; i++) {
                    synchronized (lock) {
                        stack.push(threadId * 10000 + i);
                    }
                }
                for (int i = 0; i < opsPerThread; i++) {
                    synchronized (lock) {
                        if (!stack.isEmpty()) {
                            stack.pop();
                        }
                    }
                }
            });
            threads.add(thread);
        }

        threads.forEach(t -> {
            try {
                t.join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });

        long duration = System.currentTimeMillis() - startTime;
        System.out.println("  Termine en " + duration + " ms");

        return duration;
    }
}