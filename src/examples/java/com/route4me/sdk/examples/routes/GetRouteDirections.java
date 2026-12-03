package com.route4me.sdk.examples.routes;

import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.routing.Direction;
import com.route4me.sdk.services.routing.Route;
import com.route4me.sdk.services.routing.RoutesRequest;
import com.route4me.sdk.services.routing.RoutingManager;
import java.io.IOException;

/**
 * Reads a route's driving directions with {@link RoutingManager#getRoute} and {@code directions=true}. Set
 * {@code ROUTE_ID} to the route to read.
 */
public class GetRouteDirections {
    public static void main(String[] args) {
        String routeId = System.getenv("ROUTE_ID");
        if (routeId == null || routeId.trim().isEmpty()) {
            System.err.println("Set ROUTE_ID to the route whose directions you want to read.");
            return;
        }
        try (RoutingManager manager = new RoutingManager(System.getenv("R4M_API_KEY"))) {
            Route route = manager.getRoute(new RoutesRequest().setId(routeId.trim()).setDirections(true));
            if (route == null || route.getRouteDirections() == null || route.getRouteDirections().isEmpty()) {
                System.out.println("No directions were returned for the route.");
                return;
            }
            for (Direction direction : route.getRouteDirections()) {
                System.out.println(direction);
            }
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }
}
