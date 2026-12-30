package com.route4me.sdk.examples.routes;

import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.routing.Route;
import com.route4me.sdk.services.routing.RoutesRequest;
import com.route4me.sdk.services.routing.RoutingManager;
import java.io.IOException;
import java.util.List;

/**
 * Searches V4 routes with {@link RoutingManager#getRoutes(RoutesRequest)} and the {@code query} parameter. Set
 * {@code ROUTE_QUERY} to at least four characters. Shorter searches return HTTP 409.
 * This example requests at most ten matching routes.
 */
public class SearchRoutes {
    public static void main(String[] args) {
        RoutesRequest request = searchRequest(System.getenv("ROUTE_QUERY"));
        if (request == null) {
            System.err.println("Set ROUTE_QUERY to at least four characters.");
            return;
        }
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

    static RoutesRequest searchRequest(String value) {
        String query = value == null ? "" : value.trim();
        if (query.codePointCount(0, query.length()) < 4) {
            return null;
        }
        return new RoutesRequest().setQuery(query).setLimit(10);
    }
}
