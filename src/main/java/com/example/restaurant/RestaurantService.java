package com.example.restaurant;

import java.time.Duration;
import java.util.List;
import java.util.stream.IntStream;

import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class RestaurantService {

    public String prepareMealBlocking(String meal, long delayMs) {
        sleep(delayMs);
        return meal + " is ready";
    }

    public Uni<String> prepareMealReactive(String meal, long delayMs) {
        return asyncDelay(delayMs).replaceWith(meal + " is ready");
    }

    public Uni<String> prepareMealWithFailure(String meal, long delayMs) {
        return asyncDelay(delayMs)
                .onItem()
                .transformToUni(ignored -> Uni.createFrom()
                        .failure(new IllegalStateException("Kitchen burned down while preparing " + meal)));
    }

    public Multi<String> streamAppetizers(long delayMs) {
        long safeDelay = Math.max(delayMs, 1);
        return Multi.createFrom().items("fries", "onion-rings", "nachos", "mozzarella-sticks")
                .onItem().call(item -> asyncDelay(safeDelay));
    }

    public String buildReceiptBlocking(String userId, long dbMs, long orderMs, long receiptMs) {
        String user = findUserBlocking(userId, dbMs);
        String orders = getOrdersBlocking(user, orderMs);
        return generateReceiptBlocking(orders, receiptMs);
    }

    public Uni<String> buildReceiptReactive(String userId, long dbMs, long orderMs, long receiptMs) {
        return findUserReactive(userId, dbMs)
                .onItem().transformToUni(user -> getOrdersReactive(user, orderMs))
                .onItem().transformToUni(orders -> generateReceiptReactive(orders, receiptMs));
    }

    public int blockingFanout(int orders, long perOrderMs) {
        int safeOrders = Math.max(orders, 0);
        for (int i = 0; i < safeOrders; i++) {
            sleep(perOrderMs);
        }
        return safeOrders;
    }

    public Uni<Integer> reactiveFanout(int orders, long perOrderMs) {
        int safeOrders = Math.max(orders, 0);
        List<Uni<Integer>> tasks = IntStream.range(0, safeOrders)
                .mapToObj(i -> asyncDelay(perOrderMs).replaceWith(1))
                .toList();

        if (tasks.isEmpty()) {
            return Uni.createFrom().item(0);
        }

        return Uni.join().all(tasks).andCollectFailures()
                .onItem().transform(List::size);
    }

    private String findUserBlocking(String userId, long delayMs) {
        sleep(delayMs);
        return "user-" + userId;
    }

    private Uni<String> findUserReactive(String userId, long delayMs) {
        return asyncDelay(delayMs).replaceWith("user-" + userId);
    }

    private String getOrdersBlocking(String user, long delayMs) {
        sleep(delayMs);
        return "orders-for-" + user;
    }

    private Uni<String> getOrdersReactive(String user, long delayMs) {
        return asyncDelay(delayMs).replaceWith("orders-for-" + user);
    }

    private String generateReceiptBlocking(String orders, long delayMs) {
        sleep(delayMs);
        return "receipt[" + orders + "]";
    }

    private Uni<String> generateReceiptReactive(String orders, long delayMs) {
        return asyncDelay(delayMs).replaceWith("receipt[" + orders + "]");
    }

    private Uni<Void> asyncDelay(long delayMs) {
        long safeDelay = Math.max(delayMs, 0);
        return Uni.createFrom().voidItem().onItem().delayIt().by(Duration.ofMillis(safeDelay));
    }

    private void sleep(long delayMs) {
        long safeDelay = Math.max(delayMs, 0);
        if (safeDelay == 0) {
            return;
        }
        try {
            Thread.sleep(safeDelay);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while simulating blocking I/O", e);
        }
    }
}
