package com.route4me.sdk.examples.addresses;

import com.route4me.sdk.examples.utils.ExampleInput;
import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.routing.Address;
import com.route4me.sdk.services.routing.RoutingManager;
import java.io.IOException;

/**
 * Sets the visited flag with {@link RoutingManager#updateAddressAttribute}. Set {@code ROUTE_ID} and
 * {@code ROUTE_DESTINATION_ID} to a stop of a test route and {@code ADDRESS_IS_VISITED} to true or false.
 * The address update ignores {@code is_departed}. To mark departure after a visit, use
 * {@link RoutingManager#markAddressDeparted}.
 */
public class UpdateAddressVisitStatus {
    public static void main(String[] args) {
        String routeId = System.getenv("ROUTE_ID");
        if (routeId == null || routeId.trim().isEmpty()) {
            System.err.println("Set ROUTE_ID to a route in a test account; this example changes a stop's status.");
            return;
        }
        Long destinationId = ExampleInput.toLong("ROUTE_DESTINATION_ID", System.getenv("ROUTE_DESTINATION_ID"));
        if (destinationId == null) {
            return;
        }
        if (destinationId <= 0) {
            System.err.println("ROUTE_DESTINATION_ID must be a positive number.");
            return;
        }
        Boolean visited = readVisited(System.getenv("ADDRESS_IS_VISITED"));
        if (visited == null) {
            System.err.println("Set ADDRESS_IS_VISITED to true or false.");
            return;
        }
        try (RoutingManager manager = new RoutingManager(System.getenv("R4M_API_KEY"))) {
            Address updated = update(manager, routeId.trim(), destinationId, visited);
            if (updated == null) {
                System.out.println("The update response was empty.");
                return;
            }
            System.out.println("Visited: " + updated.getIsVisited());
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }

    /** Reads an explicit flag without interpreting a misspelled value as false. */
    static Boolean readVisited(String value) {
        if (value == null) {
            return null;
        }
        if ("true".equalsIgnoreCase(value.trim())) {
            return Boolean.TRUE;
        }
        if ("false".equalsIgnoreCase(value.trim())) {
            return Boolean.FALSE;
        }
        return null;
    }

    static Address update(RoutingManager manager, String routeId, long id, boolean visited) throws APIException {
        Address change = new Address();
        change.setIsVisited(visited);
        return manager.updateAddressAttribute(routeId, id, change);
    }
}
