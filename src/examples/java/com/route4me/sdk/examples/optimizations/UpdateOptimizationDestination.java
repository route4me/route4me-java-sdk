package com.route4me.sdk.examples.optimizations;

import com.route4me.sdk.examples.utils.ExampleInput;
import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.routing.Address;
import com.route4me.sdk.services.routing.DataObject;
import com.route4me.sdk.services.routing.RoutingManager;
import java.io.IOException;

/**
 * Updates one existing optimization destination with {@link RoutingManager#updateOptimizationDestination}.
 * Uses {@code R4M_API_KEY}, the optimization ID from the first argument or {@code OPTIMIZATION_PROBLEM_ID}, and
 * the destination ID from the second argument or {@code ROUTE_DESTINATION_ID}. Choose IDs from a test account:
 * the example changes the recipient name of that destination. Verify the destination belongs to the optimization.
 * An unknown ID can create a stop if a complete address is supplied. This example sends only a name,
 * so an unknown ID causes HTTP 409 and sets the optimization to state 5 (Error).
 */
public class UpdateOptimizationDestination {
    public static void main(String[] args) {
        String optimizationId = args.length > 0 ? args[0] : System.getenv("OPTIMIZATION_PROBLEM_ID");
        if (optimizationId == null || optimizationId.trim().isEmpty()) {
            System.err.println("Set OPTIMIZATION_PROBLEM_ID or pass an optimization ID as the first argument.");
            return;
        }
        String destinationValue = args.length > 1 ? args[1] : System.getenv("ROUTE_DESTINATION_ID");
        Long destinationId = ExampleInput.toLong("ROUTE_DESTINATION_ID", destinationValue);
        if (destinationId == null) {
            return;
        }
        if (destinationId <= 0) {
            System.err.println("ROUTE_DESTINATION_ID must be a positive number.");
            return;
        }
        String apiKey = System.getenv("R4M_API_KEY");
        if (apiKey == null || apiKey.isEmpty()) {
            System.err.println("Set R4M_API_KEY to your Route4Me API key.");
            return;
        }
        Address update = new Address();
        update.setFirstName("Updated");
        update.setLastName("Recipient");
        try (RoutingManager manager = new RoutingManager(apiKey)) {
            DataObject response = manager.updateOptimizationDestination(optimizationId, destinationId, update);
            if (response == null) {
                System.out.println("The update completed without an optimization response.");
                return;
            }
            System.out.println("Optimization Problem ID: " + response.getOptimizationProblemId());
            if (response.getAddresses() != null) {
                for (Address address : response.getAddresses()) {
                    if (destinationId.equals(address.getRouteDestinationId())) {
                        System.out.println("Destination " + destinationId + ": " + address.getFirstName()
                                + " " + address.getLastName());
                    }
                }
            }
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }
}
