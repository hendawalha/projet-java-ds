package com.concurrency.benchmarks;

import org.openjdk.jmh.annotations.*;
import org.openjdk.jmh.runner.Runner;
import org.openjdk.jmh.runner.options.Options;
import org.openjdk.jmh.runner.options.OptionsBuilder;

import java.time.Duration;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Benchmarks JMH pour comparer les performances des différentes approches de concurrence
 */
@State(Scope.Benchmark)
@Warmup(iterations = 2, time = 1)
@Measurement(iterations = 3, time = 1)
@Fork(1)
@BenchmarkMode(Mode.Throughput)
@OutputTimeUnit(TimeUnit.SECONDS)
public class ConcurrencyBenchmarks {

    private static final int TASK_COUNT = 1000;
    private static final int IO_DELAY_MS = 10;

    /**
     * Benchmark 1: Virtual Threads
     */
    @Benchmark
    public void virtualThreads() throws InterruptedException {
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            CountDownLatch latch = new CountDownLatch(TASK_COUNT);

            for (int i = 0; i < TASK_COUNT; i++) {
                executor.submit(() -> {
                    try {
                        Thread.sleep(Duration.ofMillis(IO_DELAY_MS));
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    } finally {
                        latch.countDown();
                    }
                });
            }

            latch.await();
        }
    }

    /**
     * Benchmark 2: Platform Threads avec FixedThreadPool
     */
    @Benchmark
    public void platformThreadsFixed() throws InterruptedException {
        ExecutorService executor = Executors.newFixedThreadPool(200);
        CountDownLatch latch = new CountDownLatch(TASK_COUNT);

        try {
            for (int i = 0; i < TASK_COUNT; i++) {
                executor.submit(() -> {
                    try {
                        Thread.sleep(Duration.ofMillis(IO_DELAY_MS));
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    } finally {
                        latch.countDown();
                    }
                });
            }

            latch.await();
        } finally {
            executor.shutdown();
            executor.awaitTermination(1, TimeUnit.MINUTES);
        }
    }

    /**
     * Benchmark 3: CompletableFuture
     */
    @Benchmark
    public void completableFuture() {
        CompletableFuture<?>[] futures = new CompletableFuture<?>[TASK_COUNT];

        for (int i = 0; i < TASK_COUNT; i++) {
            futures[i] = CompletableFuture.runAsync(() -> {
                try {
                    Thread.sleep(Duration.ofMillis(IO_DELAY_MS));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
        }

        CompletableFuture.allOf(futures).join();
    }

    /**
     * Benchmark 4: Lock-Free Stack - Push
     */
    @Benchmark
    public void lockFreeStackPush() {
        LockFreeStack<Integer> stack = new LockFreeStack<>();

        for (int i = 0; i < 10000; i++) {
            stack.push(i);
        }
    }

    /**
     * Benchmark 5: Synchronized Stack - Push
     */
    @Benchmark
    public void synchronizedStackPush() {
        java.util.Stack<Integer> stack = new java.util.Stack<>();
        Object lock = new Object();

        for (int i = 0; i < 10000; i++) {
            synchronized (lock) {
                stack.push(i);
            }
        }
    }

    /**
     * Benchmark 6: ForkJoinPool
     */
    @Benchmark
    public void forkJoinPool() throws InterruptedException {
        ForkJoinPool pool = ForkJoinPool.commonPool();
        CountDownLatch latch = new CountDownLatch(TASK_COUNT);

        for (int i = 0; i < TASK_COUNT; i++) {
            pool.submit(() -> {
                try {
                    Thread.sleep(Duration.ofMillis(IO_DELAY_MS));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await();
    }

    // Classe Lock-Free Stack pour le benchmark
    static class LockFreeStack<T> {
        private final AtomicReference<Node<T>> head = new AtomicReference<>();

        static class Node<T> {
            final T value;
            Node<T> next;

            Node(T value, Node<T> next) {
                this.value = value;
                this.next = next;
            }
        }

        public void push(T value) {
            Node<T> newHead = new Node<>(value, null);
            Node<T> oldHead;
            do {
                oldHead = head.get();
                newHead.next = oldHead;
            } while (!head.compareAndSet(oldHead, newHead));
        }

        public T pop() {
            Node<T> oldHead;
            Node<T> newHead;
            do {
                oldHead = head.get();
                if (oldHead == null) return null;
                newHead = oldHead.next;
            } while (!head.compareAndSet(oldHead, newHead));
            return oldHead.value;
        }
    }

    /**
     * Main pour exécuter les benchmarks
     */
    public static void main(String[] args) throws Exception {
        Options opt = new OptionsBuilder()
                .include(ConcurrencyBenchmarks.class.getSimpleName())
                .forks(1)
                .build();

        new Runner(opt).run();
    }
}