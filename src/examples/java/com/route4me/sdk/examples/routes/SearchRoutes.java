package com.route4me.sdk.examples.routes;

import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.routing.Route;
import com.route4me.sdk.services.routing.RoutesRequest;
import com.route4me.sdk.services.routing.RoutingManager;
import java.io.IOException;
import java.util.List;

/**
 * Searches V4 routes with {@link RoutingManager#getRoutes(RoutesRequest)} and the {@code query} parameter. Set
 * {@code ROUTE_QUERY} to the text to search for. This example requests at most ten matching routes.
 */
public class SearchRoutes {
    public static void main(String[] args) {
        String query = System.getenv("ROUTE_QUERY");
        if (query == null || query.trim().isEmpty()) {
            System.err.println("Set ROUTE_QUERY to the text to search for in routes.");
            return;
        }
        RoutesRequest request = new RoutesRequest().setQuery(query.trim()).setLimit(10);
        try (RoutingManager manager = new RoutingManager(System.getenv("R4M_API_KEY"))) {
            List<Route> routes = manager.getRoutes(request);
            if (routes == null || routes.isEmpty()) {
                System.out.println("No routes matched the query.");
                return;
            }
            for (Route route : routes) {
                System.out.println(route);
            }
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }
}
