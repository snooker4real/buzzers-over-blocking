package com.example.restaurant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RestaurantServiceTest {

    private final RestaurantService restaurantService = new RestaurantService();

    @Test
    void fallbackShouldReturnPizza() {
        String result = restaurantService.prepareMealWithFailure("pasta", 5)
                .onFailure().recoverWithItem("fallback-pizza-ready")
                .await().indefinitely();

        assertEquals("fallback-pizza-ready", result);
    }

    @Test
    void blockingAndReactiveReceiptShouldMatch() {
        String blocking = restaurantService.buildReceiptBlocking("7", 1, 1, 1);
        String reactive = restaurantService.buildReceiptReactive("7", 1, 1, 1)
                .await().indefinitely();

        assertEquals(blocking, reactive);
    }

    @Test
    void reactiveFanoutShouldCompleteAllOrders() {
        int completed = restaurantService.reactiveFanout(10, 2)
                .await().indefinitely();

        assertTrue(completed == 10);
    }
}
