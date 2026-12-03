package com.route4me.sdk.examples.vehicles;

import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.vehicles.VehicleCapacityProfile;
import com.route4me.sdk.services.vehicles.VehicleCapacityProfilesResponse;
import com.route4me.sdk.services.vehicles.VehiclesManagerV5;
import java.io.IOException;

/**
 * Reads the first page of capacity profiles with {@link VehiclesManagerV5#getVehicleCapacityProfiles}.
 * Uses {@code R4M_API_KEY}; increase the page number to retrieve later pages.
 */
public class GetVehicleCapacityProfilesV5 {
    public static void main(String[] args) {
        String apiKey = System.getenv("R4M_API_KEY");
        if (apiKey == null || apiKey.isEmpty()) {
            System.err.println("Set R4M_API_KEY to your Route4Me API key.");
            return;
        }
        try (VehiclesManagerV5 manager = new VehiclesManagerV5(apiKey)) {
            VehicleCapacityProfilesResponse response = manager.getVehicleCapacityProfiles(1, 10);
            if (response == null || response.getData() == null || response.getData().isEmpty()) {
                System.out.println("No capacity profiles were returned for this page.");
                return;
            }
            for (VehicleCapacityProfile profile : response.getData()) {
                if (profile != null) {
                    System.out.println("Capacity profile: " + profile.getName()
                            + " (ID: " + profile.getVehicleCapacityProfileId() + ")");
                }
            }
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }
}
