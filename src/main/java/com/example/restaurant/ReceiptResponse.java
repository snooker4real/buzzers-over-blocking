package com.example.restaurant;

public record ReceiptResponse(
        String mode,
        String userId,
        String receipt,
        long elapsedMs,
        String thread) {
}
