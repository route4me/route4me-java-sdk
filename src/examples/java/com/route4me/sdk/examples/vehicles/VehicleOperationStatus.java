package com.route4me.sdk.examples.vehicles;

import com.route4me.sdk.AsyncJob;
import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.vehicles.VehicleJobResponse;
import com.route4me.sdk.services.vehicles.VehiclesManagerV5;

/** Describes one vehicle operation, checking a returned job at most once. */
final class VehicleOperationStatus {
    private VehicleOperationStatus() {
    }

    static String describe(VehiclesManagerV5 manager, AsyncJob job, int count) throws APIException {
        String jobId = job.getJobId();
        if (jobId == null || jobId.isEmpty()) {
            if (count == 1 && job.getStatusCode() != 202) {
                return "The API processed one vehicle immediately. There is no background job to check.";
            }
            return "No job ID was returned. Check the vehicle records before retrying.";
        }
        VehicleJobResponse status = manager.getVehicleJobStatus(jobId);
        return "Job " + jobId + " status: " + (status == null ? "unavailable" : status.getStatus());
    }
}
