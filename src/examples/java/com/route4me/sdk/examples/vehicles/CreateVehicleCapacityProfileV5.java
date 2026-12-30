package com.route4me.sdk.examples.vehicles;

import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.vehicles.VehicleCapacityProfile;
import com.route4me.sdk.services.vehicles.VehicleCapacityProfileResponse;
import com.route4me.sdk.services.vehicles.VehiclesManagerV5;
import java.io.IOException;

/**
 * Creates a capacity profile with {@link VehiclesManagerV5#createVehicleCapacityProfile}. Uses {@code R4M_API_KEY};
 * run this example against a test account because it creates a profile. Save the returned ID for get and delete.
 */
public class CreateVehicleCapacityProfileV5 {
    public static void main(String[] args) {
        String apiKey = System.getenv("R4M_API_KEY");
        if (apiKey == null || apiKey.isEmpty()) {
            System.err.println("Set R4M_API_KEY to your Route4Me API key.");
            return;
        }
        try (VehiclesManagerV5 manager = new VehiclesManagerV5(apiKey)) {
            VehicleCapacityProfile profile = new VehicleCapacityProfile();
            profile.setName("SDK example capacity profile");
            profile.setMaxItemsNumber(100);
            VehicleCapacityProfileResponse response = manager.createVehicleCapacityProfile(profile);
            if (response == null || response.getData() == null) {
                System.out.println("Create request completed without capacity profile details.");
                return;
            }
            VehicleCapacityProfile created = response.getData();
            System.out.println("Created capacity profile: " + created.getName()
                    + " (ID: " + created.getVehicleCapacityProfileId() + ")");
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }
}
