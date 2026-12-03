package com.route4me.sdk.examples.locations;

import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.locations.LocationManager;
import java.io.IOException;

/**
 * Deletes a test location type with {@link LocationManager#deleteLocationType}. Set {@code LOCATION_TYPE_ID} to
 * the type to delete; the example changes the account.
 */
public class DeleteLocationType {
    public static void main(String[] args) {
        String typeId = args.length > 0 ? args[0] : System.getenv("LOCATION_TYPE_ID");
        if (typeId == null || typeId.trim().isEmpty()) {
            System.err.println("Pass a test location type ID or set LOCATION_TYPE_ID; this example deletes it.");
            return;
        }
        try (LocationManager manager = new LocationManager(System.getenv("R4M_API_KEY"))) {
            System.out.println(manager.deleteLocationType(typeId.trim()));
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }
}
