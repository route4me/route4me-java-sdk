package com.route4me.sdk.examples.routedestinations;

import com.route4me.sdk.examples.utils.ExampleInput;
import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.routedestinations.DeleteDestinationResponse;
import com.route4me.sdk.services.routedestinations.RouteDestinationsManager;
import java.io.IOException;

/**
 * Deletes one stop with {@link RouteDestinationsManager#deleteDestination(long)}. Set {@code R4M_API_KEY}
 * for a test account and {@code ROUTE_DESTINATION_ID} to a stop you intend to remove.
 */
public class DeleteDestination {
    public static void main(String[] args) {
        String apiKey = System.getenv("R4M_API_KEY");
        Long id = ExampleInput.toLong("ROUTE_DESTINATION_ID", System.getenv("ROUTE_DESTINATION_ID"));
        if (apiKey == null || apiKey.trim().isEmpty() || id == null || id <= 0) {
            System.err.println("Set R4M_API_KEY and the positive ROUTE_DESTINATION_ID of a test stop to delete.");
            return;
        }
        try (RouteDestinationsManager manager = new RouteDestinationsManager(apiKey)) {
            System.out.println(delete(manager, id));
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }

    static String delete(RouteDestinationsManager manager, long id) throws APIException {
        DeleteDestinationResponse result = manager.deleteDestination(id);
        if (result != null && Boolean.TRUE.equals(result.getDeleted())
                && Long.valueOf(id).equals(result.getRouteDestinationId())) {
            return "Deleted destination " + id;
        }
        return "The API did not confirm deletion of destination " + id;
    }
}
