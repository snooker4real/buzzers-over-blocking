package com.example.restaurant;

import io.smallrye.common.annotation.Blocking;
import io.smallrye.mutiny.Uni;
import jakarta.inject.Inject;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;

@Path("/bench")
@Produces(MediaType.APPLICATION_JSON)
public class BenchmarkResource {

    @Inject
    RestaurantService restaurantService;

    @GET
    @Path("/blocking/receipt/{userId}")
    @Blocking
    public ReceiptResponse blockingReceipt(@PathParam("userId") String userId,
                                           @DefaultValue("100") @QueryParam("dbMs") long dbMs,
                                           @DefaultValue("200") @QueryParam("orderMs") long orderMs,
                                           @DefaultValue("50") @QueryParam("receiptMs") long receiptMs) {
        long start = System.nanoTime();
        String receipt = restaurantService.buildReceiptBlocking(userId, dbMs, orderMs, receiptMs);
        return new ReceiptResponse("blocking", userId, receipt, elapsedMs(start), Thread.currentThread().getName());
    }

    @GET
    @Path("/reactive/receipt/{userId}")
    public Uni<ReceiptResponse> reactiveReceipt(@PathParam("userId") String userId,
                                                @DefaultValue("100") @QueryParam("dbMs") long dbMs,
                                                @DefaultValue("200") @QueryParam("orderMs") long orderMs,
                                                @DefaultValue("50") @QueryParam("receiptMs") long receiptMs) {
        long start = System.nanoTime();
        return restaurantService.buildReceiptReactive(userId, dbMs, orderMs, receiptMs)
                .onItem().transform(receipt ->
                        new ReceiptResponse("reactive", userId, receipt, elapsedMs(start), Thread.currentThread().getName()));
    }

    @GET
    @Path("/blocking/fanout")
    @Blocking
    public FanoutResponse blockingFanout(@DefaultValue("20") @QueryParam("orders") int orders,
                                         @DefaultValue("20") @QueryParam("perOrderMs") long perOrderMs) {
        long start = System.nanoTime();
        int completed = restaurantService.blockingFanout(orders, perOrderMs);
        return new FanoutResponse("blocking", orders, completed, elapsedMs(start), Thread.currentThread().getName());
    }

    @GET
    @Path("/reactive/fanout")
    public Uni<FanoutResponse> reactiveFanout(@DefaultValue("20") @QueryParam("orders") int orders,
                                              @DefaultValue("20") @QueryParam("perOrderMs") long perOrderMs) {
        long start = System.nanoTime();
        return restaurantService.reactiveFanout(orders, perOrderMs)
                .onItem().transform(completed ->
                        new FanoutResponse("reactive", orders, completed, elapsedMs(start), Thread.currentThread().getName()));
    }

    private static long elapsedMs(long startNanos) {
        return (System.nanoTime() - startNanos) / 1_000_000;
    }
}
