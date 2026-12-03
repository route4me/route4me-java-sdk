package com.route4me.sdk.examples.routedestinations;

import com.google.gson.JsonObject;
import com.route4me.sdk.examples.utils.ExampleInput;
import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.routedestinations.RouteDestinationsManager;
import java.io.IOException;

/** Deletes one destination. Set ROUTE_DESTINATION_ID to a stop in a test account that you intend to remove. */
public class DeleteDestination {
    public static void main(String[] args) {
        Long id = ExampleInput.toLong("ROUTE_DESTINATION_ID", System.getenv("ROUTE_DESTINATION_ID"));
        if (id == null || id <= 0) {
            System.err.println("Set ROUTE_DESTINATION_ID to the positive ID of a stop to delete.");
            return;
        }
        try (RouteDestinationsManager manager = new RouteDestinationsManager(System.getenv("R4M_API_KEY"))) {
            JsonObject deleted = manager.deleteDestination(id);
            System.out.println(deleted == null ? "The server returned no address details." : deleted);
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }
}
