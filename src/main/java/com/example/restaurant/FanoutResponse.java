package com.example.restaurant;

public record FanoutResponse(
        String mode,
        int orders,
        int completed,
        long elapsedMs,
        String thread) {
}
