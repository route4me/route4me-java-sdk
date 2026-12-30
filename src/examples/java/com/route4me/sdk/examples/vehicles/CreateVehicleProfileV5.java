package com.route4me.sdk.examples.vehicles;

import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.vehicles.VehicleProfile;
import com.route4me.sdk.services.vehicles.VehiclesManagerV5;
import java.io.IOException;

/**
 * Creates a vehicle profile with {@link VehiclesManagerV5#createVehicleProfile}. Use {@code R4M_API_KEY} from a
 * test account. The dimensions are in feet and both weights are in pounds. The example sends each unit explicitly
 * so the measurements do not depend on the account defaults. Save the ID for the get and delete examples.
 */
public class CreateVehicleProfileV5 {
    public static void main(String[] args) {
        String apiKey = System.getenv("R4M_API_KEY");
        if (apiKey == null || apiKey.isEmpty()) {
            System.err.println("Set R4M_API_KEY to your Route4Me API key.");
            return;
        }
        try (VehiclesManagerV5 manager = new VehiclesManagerV5(apiKey)) {
            VehicleProfile created = manager.createVehicleProfile(exampleProfile());
            if (created == null) {
                System.out.println("Create request completed without profile details.");
                return;
            }
            System.out.println("Created profile " + created.getName()
                    + " (ID " + created.getVehicleProfileId() + ")");
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }

    static VehicleProfile exampleProfile() {
        VehicleProfile profile = new VehicleProfile();
        profile.setName("SDK example vehicle profile");
        profile.setHeight(10.0);
        profile.setHeightUnit("ft");
        profile.setWidth(8.0);
        profile.setWidthUnit("ft");
        profile.setLength(24.0);
        profile.setLengthUnit("ft");
        profile.setWeight(12000.0);
        profile.setWeightUnit("lb");
        profile.setMaxWeightPerAxle(8000.0);
        profile.setMaxWeightPerAxleUnit("lb");
        return profile;
    }
}
