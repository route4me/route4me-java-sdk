package com.route4me.sdk.examples.vehicles;

import com.route4me.sdk.examples.utils.ExampleInput;
import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.vehicles.VehiclesManagerV5;
import java.io.IOException;

/**
 * Deletes a vehicle profile with {@link VehiclesManagerV5#deleteVehicleProfile}. Uses {@code R4M_API_KEY} and the
 * profile ID from the first argument or {@code VEHICLE_PROFILE_ID}. Choose a disposable profile in a test account;
 * a missing or malformed ID stops the example before it sends a request.
 */
public class DeleteVehicleProfileV5 {
    public static void main(String[] args) {
        String value = args.length > 0 ? args[0] : System.getenv("VEHICLE_PROFILE_ID");
        Integer profileId = ExampleInput.toInteger("VEHICLE_PROFILE_ID", value);
        if (profileId == null) {
            return;
        }
        if (profileId <= 0) {
            System.err.println("VEHICLE_PROFILE_ID must be a positive number.");
            return;
        }
        String apiKey = System.getenv("R4M_API_KEY");
        if (apiKey == null || apiKey.isEmpty()) {
            System.err.println("Set R4M_API_KEY to your Route4Me API key.");
            return;
        }
        try (VehiclesManagerV5 manager = new VehiclesManagerV5(apiKey)) {
            manager.deleteVehicleProfile(profileId.toString());
            System.out.println("Delete request completed for profile: " + profileId);
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }
}
