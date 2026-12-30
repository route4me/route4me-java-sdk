package com.route4me.sdk.examples.locations;

import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.locations.LocationManager;
import java.io.IOException;

/** Gets one location type with {@link LocationManager#getLocationTypeById}; set {@code LOCATION_TYPE_ID}. */
public class GetLocationTypeById {
    public static void main(String[] args) {
        String typeId = args.length > 0 ? args[0] : System.getenv("LOCATION_TYPE_ID");
        if (typeId == null || typeId.trim().isEmpty()) {
            System.err.println("Pass a location type ID or set LOCATION_TYPE_ID.");
            return;
        }
        try (LocationManager manager = new LocationManager(System.getenv("R4M_API_KEY"))) {
            System.out.println(manager.getLocationTypeById(typeId.trim()));
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }
}
