package com.route4me.sdk.examples.vehicles;

import com.route4me.sdk.AsyncJob;
import com.route4me.sdk.examples.utils.ExampleInput;
import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.vehicles.VehiclesManagerV5;
import java.io.IOException;
import java.util.List;

/**
 * Deletes selected vehicles with {@link VehiclesManagerV5#deleteVehicles}.
 * Pass test vehicle IDs as arguments or in {@code VEHICLE_IDS}, separated by commas.
 * A single ID is processed immediately. For a batch, the example checks the job status once.
 */
public class DeleteVehiclesV5 {
    public static void main(String[] args) {
        String text = args.length > 0 ? String.join(",", args) : System.getenv("VEHICLE_IDS");
        List<String> ids = ExampleInput.toList(args.length > 0 ? "The argument list" : "VEHICLE_IDS", text);
        if (ids == null) {
            return;
        }
        if (ids.isEmpty()) {
            System.err.println("Pass vehicle IDs as arguments or set VEHICLE_IDS to the comma-separated IDs of"
                    + " vehicles of a test account. This example deletes them.");
            return;
        }
        String apiKey = System.getenv("R4M_API_KEY");
        try (VehiclesManagerV5 manager = new VehiclesManagerV5(apiKey)) {
            AsyncJob job = manager.deleteVehicles(ids.toArray(new String[0]));
            System.out.println("Deletion response: HTTP " + job.getStatusCode());
            System.out.println(VehicleOperationStatus.describe(manager, job, ids.size()));
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }
}
