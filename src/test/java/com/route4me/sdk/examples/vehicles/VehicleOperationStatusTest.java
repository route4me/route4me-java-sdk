package com.route4me.sdk.examples.vehicles;

import com.route4me.sdk.AsyncJob;
import com.route4me.sdk.services.vehicles.VehiclesManagerV5;
import com.route4me.sdk.testsupport.MockHttp;
import org.junit.Rule;
import org.junit.Test;

import static org.junit.Assert.assertTrue;

public class VehicleOperationStatusTest {
    @Rule
    public final MockHttp http = new MockHttp();

    @Test
    public void reportsImmediateAndUnconfirmedResponsesWithoutPolling() throws Exception {
        try (VehiclesManagerV5 manager = http.install(new VehiclesManagerV5(MockHttp.API_KEY))) {
            AsyncJob immediate = new AsyncJob(200, null, null, null);
            AsyncJob queued = new AsyncJob(202, null, null, null);
            assertTrue(VehicleOperationStatus.describe(manager, immediate, 1).contains("immediately"));
            assertTrue(VehicleOperationStatus.describe(manager, queued, 2).contains("No job ID"));
        }
        http.assertNoRequests();
    }

    @Test
    public void readsTheReturnedJobOnce() throws Exception {
        http.respond(200, MockHttp.json("{'job_id':'JOB-1','status':'processing'}"));
        try (VehiclesManagerV5 manager = http.install(new VehiclesManagerV5(MockHttp.API_KEY))) {
            AsyncJob job = new AsyncJob(202, "JOB-1", null, null);
            assertTrue(VehicleOperationStatus.describe(manager, job, 2).contains("processing"));
        }
        http.request().assertPath("/modules/api/v5.0/vehicles/job-tracker/status/JOB-1");
    }
}
