package com.route4me.sdk.examples.routes;

import com.route4me.sdk.examples.utils.ExampleInput;
import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.routing.Address;
import com.route4me.sdk.services.routing.Route;
import com.route4me.sdk.services.routing.RouteUpdateParameters;
import com.route4me.sdk.services.routing.RoutesRequest;
import com.route4me.sdk.services.routing.RoutingManager;
import java.io.IOException;
import java.util.Arrays;

/**
 * Swaps the sequence numbers of two selected stops with
 * {@link RoutingManager#updateRoute(Route, RouteUpdateParameters)}, with reoptimization disabled. Set
 * {@code ROUTE_ID}, {@code ROUTE_DESTINATION_ID} and {@code ROUTE_DESTINATION_ID_2} to a route and two different
 * non-depot stops of that route in a test account. The API always keeps the depot first.
 * Only the two selected stops and their new sequence numbers are sent.
 */
public class ManuallyResequenceRoute {
    public static void main(String[] args) {
        String routeId = System.getenv("ROUTE_ID");
        if (routeId == null || routeId.trim().isEmpty()) {
            System.err.println("Set ROUTE_ID to a route in a test account; this example swaps two stop positions.");
            return;
        }
        Long firstId = ExampleInput.toLong("ROUTE_DESTINATION_ID", System.getenv("ROUTE_DESTINATION_ID"));
        Long secondId = ExampleInput.toLong("ROUTE_DESTINATION_ID_2", System.getenv("ROUTE_DESTINATION_ID_2"));
        if (firstId == null || secondId == null) {
            return;
        }
        if (firstId <= 0 || secondId <= 0 || firstId.equals(secondId)) {
            System.err.println("Set two different positive route destination IDs.");
            return;
        }
        try (RoutingManager manager = new RoutingManager(System.getenv("R4M_API_KEY"))) {
            System.out.println(swap(manager, routeId.trim(), firstId, secondId));
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }

    static String swap(RoutingManager manager, String routeId, Long firstId, Long secondId) throws APIException {
        Route current = manager.getRoute(new RoutesRequest().setId(routeId));
        Address first = findStop(current, firstId);
        Address second = findStop(current, secondId);
        if (first == null || second == null || first.getSequenceNo() == null || second.getSequenceNo() == null) {
            return "Both selected stops and their sequence numbers must be present in the route.";
        }
        if (!Boolean.FALSE.equals(first.getDepot()) || !Boolean.FALSE.equals(second.getDepot())) {
            return "Choose two non-depot stops. The route was not changed.";
        }
        Address firstChange = new Address();
        firstChange.setRouteDestinationId(firstId);
        firstChange.setSequenceNo(second.getSequenceNo());
        Address secondChange = new Address();
        secondChange.setRouteDestinationId(secondId);
        secondChange.setSequenceNo(first.getSequenceNo());
        Route change = new Route();
        change.setId(routeId);
        change.setAddresses(Arrays.asList(firstChange, secondChange));
        Route updated = manager.updateRoute(change, new RouteUpdateParameters().setReoptimize(false));
        return updated == null ? "The update response was empty." : "Updated route: " + updated.getId();
    }

    /** Finds a selected stop without relying on the order of the response addresses. */
    private static Address findStop(Route route, Long destinationId) {
        if (route != null && route.getAddresses() != null) {
            for (Address address : route.getAddresses()) {
                if (address != null && destinationId.equals(address.getRouteDestinationId())) {
                    return address;
                }
            }
        }
        return null;
    }
}
