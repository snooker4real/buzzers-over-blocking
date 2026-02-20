package com.example.restaurant;

import java.util.Arrays;
import java.util.function.Supplier;

public final class BenchmarkRunner {

    private BenchmarkRunner() {
    }

    public static void main(String[] args) {
        RestaurantService service = new RestaurantService();

        int iterations = Integer.parseInt(System.getProperty("bench.iterations", "50"));
        long dbMs = Long.parseLong(System.getProperty("bench.dbMs", "20"));
        long orderMs = Long.parseLong(System.getProperty("bench.orderMs", "40"));
        long receiptMs = Long.parseLong(System.getProperty("bench.receiptMs", "10"));
        int fanoutOrders = Integer.parseInt(System.getProperty("bench.fanoutOrders", "20"));
        long fanoutDelayMs = Long.parseLong(System.getProperty("bench.fanoutDelayMs", "8"));

        System.out.println("=== Local Benchmark Runner ===");
        System.out.println("iterations=" + iterations + ", dbMs=" + dbMs + ", orderMs=" + orderMs + ", receiptMs=" + receiptMs);
        System.out.println("fanoutOrders=" + fanoutOrders + ", fanoutDelayMs=" + fanoutDelayMs);
        System.out.println();

        run("blocking-receipt", iterations, () -> service.buildReceiptBlocking("42", dbMs, orderMs, receiptMs));
        run("reactive-receipt", iterations, () -> service.buildReceiptReactive("42", dbMs, orderMs, receiptMs).await().indefinitely());
        run("blocking-fanout", iterations, () -> service.blockingFanout(fanoutOrders, fanoutDelayMs));
        run("reactive-fanout", iterations, () -> service.reactiveFanout(fanoutOrders, fanoutDelayMs).await().indefinitely());
    }

    private static void run(String name, int iterations, Supplier<Object> task) {
        long[] durations = new long[iterations];

        for (int i = 0; i < iterations; i++) {
            long start = System.nanoTime();
            task.get();
            durations[i] = System.nanoTime() - start;
        }

        Arrays.sort(durations);
        double avgMs = Arrays.stream(durations).average().orElse(0) / 1_000_000.0;
        double p95Ms = durations[Math.max(0, (int) Math.ceil(iterations * 0.95) - 1)] / 1_000_000.0;
        double minMs = durations[0] / 1_000_000.0;
        double maxMs = durations[durations.length - 1] / 1_000_000.0;

        System.out.printf("%s -> avg=%.2f ms, p95=%.2f ms, min=%.2f ms, max=%.2f ms%n",
                name, avgMs, p95Ms, minMs, maxMs);
    }
}
