package com.route4me.sdk.examples.vehicles;

import com.route4me.sdk.AsyncJob;
import com.route4me.sdk.services.vehicles.VehiclesManagerV5;
import com.route4me.sdk.testsupport.MockHttp;
import org.junit.Rule;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class VehicleOperationStatusTest {
    @Rule
    public final MockHttp http = new MockHttp();

    @Test
    public void reportsImmediateAndUnconfirmedResponsesWithoutPolling() throws Exception {
        http.respondToAll(202, "[]");
        try (VehiclesManagerV5 manager = http.install(new VehiclesManagerV5(MockHttp.API_KEY))) {
            String[] one = {"VEH-1"};
            String[] two = {"VEH-1", "VEH-2"};
            AsyncJob deactivated = manager.deactivateVehicles(one);
            AsyncJob deleted = manager.deleteVehicles(one);
            AsyncJob restored = manager.restoreVehicles(one);
            AsyncJob batch = manager.deleteVehicles(two);

            assertTrue(VehicleOperationStatus.describe(manager, deactivated, one.length).contains("immediately"));
            assertTrue(VehicleOperationStatus.describe(manager, deleted, one.length).contains("immediately"));
            assertTrue(VehicleOperationStatus.describe(manager, restored, one.length).contains("immediately"));
            assertTrue(VehicleOperationStatus.describe(manager, batch, two.length).contains("No job ID"));
        }
        assertEquals(4, http.requestCount());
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
