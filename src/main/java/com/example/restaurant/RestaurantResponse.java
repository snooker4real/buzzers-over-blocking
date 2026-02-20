package com.example.restaurant;

public record RestaurantResponse(
        String mode,
        String scenario,
        String result,
        long elapsedMs,
        String thread) {
}
