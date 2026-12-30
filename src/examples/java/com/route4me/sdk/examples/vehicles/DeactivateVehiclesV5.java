package com.route4me.sdk.examples.vehicles;

import com.route4me.sdk.AsyncJob;
import com.route4me.sdk.examples.utils.ExampleInput;
import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.vehicles.VehiclesManagerV5;
import java.io.IOException;
import java.util.List;

/**
 * Deactivates only pending telematics imports that have never been activated.
 * Use {@link VehiclesManagerV5#deleteVehicles} for active vehicles. A single active ID returns 404.
 * A batch of active IDs can return 202 without changing any vehicles.
 * Pass test vehicle IDs as arguments or in {@code VEHICLE_IDS}, separated by commas.
 * A single ID is processed immediately. For a batch, the example checks the job status once.
 */
public class DeactivateVehiclesV5 {
    public static void main(String[] args) {
        String text = args.length > 0 ? String.join(",", args) : System.getenv("VEHICLE_IDS");
        List<String> ids = ExampleInput.toList(args.length > 0 ? "The argument list" : "VEHICLE_IDS", text);
        if (ids == null) {
            return;
        }
        if (ids.isEmpty()) {
            System.err.println("Pass vehicle IDs as arguments or set VEHICLE_IDS to the comma-separated IDs of"
                    + " vehicles of a test account. This example deactivates them.");
            return;
        }
        System.out.println("Pending telematics imports only. For active vehicles use deleteVehicles.");
        String apiKey = System.getenv("R4M_API_KEY");
        try (VehiclesManagerV5 manager = new VehiclesManagerV5(apiKey)) {
            AsyncJob job = manager.deactivateVehicles(ids.toArray(new String[0]));
            System.out.println("Deactivation response: HTTP " + job.getStatusCode());
            System.out.println(VehicleOperationStatus.describe(manager, job, ids.size()));
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }
}
