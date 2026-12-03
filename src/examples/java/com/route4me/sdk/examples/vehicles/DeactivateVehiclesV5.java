package com.route4me.sdk.examples.vehicles;

import com.route4me.sdk.AsyncJob;
import com.route4me.sdk.examples.utils.ExampleInput;
import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.vehicles.VehicleJobResponse;
import com.route4me.sdk.services.vehicles.VehiclesManagerV5;
import java.io.IOException;
import java.util.List;

/**
 * Deactivates vehicles in one asynchronous job with {@link VehiclesManagerV5#deactivateVehicles}, then reads the
 * job status once with {@link VehiclesManagerV5#getVehicleJobStatus}. Arguments: the vehicle IDs; without them,
 * the example reads the comma-separated IDs in {@code VEHICLE_IDS}. Use vehicles of a test account: the example
 * deactivates them. A submitted job may still be processing when this example finishes.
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
                    + " vehicles of a test account; this example deactivates them.");
            return;
        }
        String apiKey = System.getenv("R4M_API_KEY");
        try (VehiclesManagerV5 manager = new VehiclesManagerV5(apiKey)) {
            AsyncJob job = manager.deactivateVehicles(ids.toArray(new String[0]));
            System.out.println("Deactivation response: HTTP " + job.getStatusCode());
            String jobId = job.getJobId();
            if (jobId == null || jobId.isEmpty()) {
                System.out.println("The response did not include a job ID.");
                return;
            }
            System.out.println("Job ID: " + jobId);
            VehicleJobResponse status = manager.getVehicleJobStatus(jobId);
            if (status == null) {
                System.out.println("The job status response was empty.");
                return;
            }
            System.out.println("Job status: " + status.getStatus());
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }
}
