package com.route4me.sdk.examples.addresses;

import com.route4me.sdk.examples.utils.ExampleInput;
import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.routing.Address;
import com.route4me.sdk.services.routing.RoutingManager;
import java.io.IOException;

/**
 * Sets a stop's detected visited and/or departed flags with {@link RoutingManager#updateAddressAttribute}.
 * Set {@code ROUTE_ID} and {@code ROUTE_DESTINATION_ID} to a stop of a test route, and set one or both of
 * {@code ADDRESS_IS_VISITED} and {@code ADDRESS_IS_DEPARTED} to {@code true} or {@code false}. An unset flag is
 * omitted from the update; both flags can be sent together in one request.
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
        String visitedValue = System.getenv("ADDRESS_IS_VISITED");
        String departedValue = System.getenv("ADDRESS_IS_DEPARTED");
        if (visitedValue == null && departedValue == null) {
            System.err.println("Set ADDRESS_IS_VISITED and/or ADDRESS_IS_DEPARTED to true or false.");
            return;
        }
        Address change = new Address();
        if (visitedValue != null) {
            Boolean visited = readFlag("ADDRESS_IS_VISITED", visitedValue);
            if (visited == null) {
                return;
            }
            change.setIsVisited(visited);
        }
        if (departedValue != null) {
            Boolean departed = readFlag("ADDRESS_IS_DEPARTED", departedValue);
            if (departed == null) {
                return;
            }
            change.setIsDeparted(departed);
        }
        try (RoutingManager manager = new RoutingManager(System.getenv("R4M_API_KEY"))) {
            Address updated = manager.updateAddressAttribute(routeId.trim(), destinationId, change);
            if (updated == null) {
                System.out.println("The update response was empty.");
                return;
            }
            System.out.println("Visited: " + updated.getIsVisited() + ", departed: " + updated.getIsDeparted());
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }

    /** Reads an explicit flag without interpreting a misspelled value as false. */
    private static Boolean readFlag(String name, String value) {
        if ("true".equalsIgnoreCase(value.trim())) {
            return Boolean.TRUE;
        }
        if ("false".equalsIgnoreCase(value.trim())) {
            return Boolean.FALSE;
        }
        System.err.println("Set " + name + " to true or false.");
        return null;
    }
}
