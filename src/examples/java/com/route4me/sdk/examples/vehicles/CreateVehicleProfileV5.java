package com.route4me.sdk.examples.vehicles;

import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.vehicles.VehicleProfile;
import com.route4me.sdk.services.vehicles.VehiclesManagerV5;
import java.io.IOException;

/**
 * Creates a vehicle profile with {@link VehiclesManagerV5#createVehicleProfile}. Uses {@code R4M_API_KEY}; run this
 * example against a test account because it creates a profile. Save the returned ID for the get and delete examples.
 */
public class CreateVehicleProfileV5 {
    public static void main(String[] args) {
        String apiKey = System.getenv("R4M_API_KEY");
        if (apiKey == null || apiKey.isEmpty()) {
            System.err.println("Set R4M_API_KEY to your Route4Me API key.");
            return;
        }
        try (VehiclesManagerV5 manager = new VehiclesManagerV5(apiKey)) {
            VehicleProfile profile = new VehicleProfile();
            profile.setName("SDK example vehicle profile");
            VehicleProfile created = manager.createVehicleProfile(profile);
            if (created == null) {
                System.out.println("Create request completed without profile details.");
                return;
            }
            System.out.println("Created profile: " + created.getName()
                    + " (ID: " + created.getVehicleProfileId() + ")");
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }
}
