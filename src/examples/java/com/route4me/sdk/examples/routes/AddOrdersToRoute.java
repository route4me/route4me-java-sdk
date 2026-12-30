package com.route4me.sdk.examples.routes;

import com.route4me.sdk.examples.utils.ExampleInput;
import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.routing.Address;
import com.route4me.sdk.services.routing.Route;
import com.route4me.sdk.services.routing.RoutingManager;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Adds existing orders to a route with {@link RoutingManager#updateRoute(Route)}. Set {@code ROUTE_ID} and
 * {@code ORDER_IDS} to the comma-separated numeric IDs of existing orders in a test account. The addresses body
 * contains each {@code order_id}. The API supplies the order's address data and places new stops immediately
 * after the start of the route by default.
 */
public class AddOrdersToRoute {
    public static void main(String[] args) {
        String routeId = System.getenv("ROUTE_ID");
        if (routeId == null || routeId.trim().isEmpty()) {
            System.err.println("Set ROUTE_ID to a route in a test account; this example adds orders to it.");
            return;
        }
        List<Integer> orderIds = ExampleInput.toIntegers("ORDER_IDS", System.getenv("ORDER_IDS"));
        if (orderIds == null) {
            return;
        }
        if (orderIds.isEmpty()) {
            System.err.println("Set ORDER_IDS to the comma-separated numeric IDs of the orders to add.");
            return;
        }
        List<Address> addresses = new ArrayList<>();
        for (Integer orderId : orderIds) {
            if (orderId <= 0) {
                System.err.println("ORDER_IDS must contain positive numbers.");
                return;
            }
            Address address = new Address();
            address.setOrderId(orderId);
            addresses.add(address);
        }
        Route change = new Route();
        change.setId(routeId.trim());
        change.setAddresses(addresses);
        try (RoutingManager manager = new RoutingManager(System.getenv("R4M_API_KEY"))) {
            Route updated = manager.updateRoute(change);
            System.out.println(updated == null ? "The update response was empty."
                    : "Updated route: " + updated.getId());
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }
}
