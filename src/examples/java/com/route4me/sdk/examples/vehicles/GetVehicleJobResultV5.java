package com.route4me.sdk.examples.vehicles;

import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.vehicles.VehiclesManagerV5;
import java.io.IOException;

/**
 * Reads the result of a completed vehicle job with {@link VehiclesManagerV5#getVehicleJobResult}. Pass the job ID
 * as an argument or set {@code VEHICLE_JOB_ID}; obtain it from an accepted vehicle operation and check its status
 * with {@link VehiclesManagerV5#getVehicleJobStatus} before reading the result.
 */
public class GetVehicleJobResultV5 {
    public static void main(String[] args) {
        String jobId = args.length > 0 ? args[0] : System.getenv("VEHICLE_JOB_ID");
        if (jobId == null || jobId.trim().isEmpty()) {
            System.err.println("Pass a completed vehicle job ID or set VEHICLE_JOB_ID.");
            return;
        }
        try (VehiclesManagerV5 manager = new VehiclesManagerV5(System.getenv("R4M_API_KEY"))) {
            System.out.println(manager.getVehicleJobResult(jobId.trim()));
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }
}
