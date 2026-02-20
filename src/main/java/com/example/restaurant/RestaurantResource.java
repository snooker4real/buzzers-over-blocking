package com.example.restaurant;

import io.smallrye.common.annotation.Blocking;
import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.Uni;
import jakarta.inject.Inject;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import org.jboss.resteasy.reactive.RestStreamElementType;

@Path("/restaurant")
@Produces(MediaType.APPLICATION_JSON)
public class RestaurantResource {

    @Inject
    RestaurantService restaurantService;

    @GET
    @Path("/blocking/meal/{meal}")
    @Blocking
    public RestaurantResponse blockingMeal(@PathParam("meal") String meal, @DefaultValue("350") @QueryParam("delayMs") long delayMs) {
        long start = System.nanoTime();
        String result = restaurantService.prepareMealBlocking(meal, delayMs);
        return new RestaurantResponse("blocking", "meal", result, elapsedMs(start), Thread.currentThread().getName());
    }

    @GET
    @Path("/reactive/meal/{meal}")
    public Uni<RestaurantResponse> reactiveMeal(@PathParam("meal") String meal, @DefaultValue("350") @QueryParam("delayMs") long delayMs) {
        long start = System.nanoTime();
        return restaurantService.prepareMealReactive(meal, delayMs)
                .onItem().transform(result ->
                        new RestaurantResponse("reactive", "meal", result, elapsedMs(start), Thread.currentThread().getName()));
    }

    @GET
    @Path("/reactive/disaster/{meal}")
    public Uni<RestaurantResponse> reactiveFailureFallback(@PathParam("meal") String meal,
                                                           @DefaultValue("250") @QueryParam("delayMs") long delayMs) {
        long start = System.nanoTime();
        return restaurantService.prepareMealWithFailure(meal, delayMs)
                .onFailure().recoverWithItem("fallback-pizza-ready")
                .onItem().transform(result ->
                        new RestaurantResponse("reactive", "failure-fallback", result, elapsedMs(start),
                                Thread.currentThread().getName()));
    }

    @GET
    @Path("/reactive/appetizers")
    @Produces(MediaType.SERVER_SENT_EVENTS)
    @RestStreamElementType(MediaType.TEXT_PLAIN)
    public Multi<String> appetizerStream(@DefaultValue("150") @QueryParam("delayMs") long delayMs) {
        return restaurantService.streamAppetizers(delayMs);
    }

    private static long elapsedMs(long startNanos) {
        return (System.nanoTime() - startNanos) / 1_000_000;
    }
}
