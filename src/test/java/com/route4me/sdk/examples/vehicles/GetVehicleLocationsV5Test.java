package com.route4me.sdk.examples.vehicles;

import com.route4me.sdk.services.vehicles.VehiclesManagerV5;
import com.route4me.sdk.testsupport.MockHttp;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.Rule;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class GetVehicleLocationsV5Test {
    @Rule
    public final MockHttp http = new MockHttp();

    @Test
    public void argumentsOverrideConfiguredIdsAndPrintEachPosition() throws Exception {
        List<String> ids = GetVehicleLocationsV5.vehicleIds(new String[] {" A ", "B"}, "C");
        http.respond(200, MockHttp.json("{'data':[{'vehicle_id':'A','lat':40.5,'lng':-74.5},null,"
                + "{'vehicle_id':'B','lat':0.0,'lng':12.5}]}"));

        assertEquals("A: 40.5, -74.5" + System.lineSeparator() + "B: 0.0, 12.5" + System.lineSeparator(),
                exampleOutput(ids));
        http.request().assertQueryValues("ids[]", "A", "B");
    }

    @Test
    public void configuredIdsAreTrimmedAndEmptyResultIsReported() throws Exception {
        List<String> ids = GetVehicleLocationsV5.vehicleIds(new String[0], " A, B ");
        http.respond(200, MockHttp.json("{'data':[]}"));

        assertEquals("No vehicle positions returned." + System.lineSeparator(), exampleOutput(ids));
        http.request().assertQueryValues("ids[]", "A", "B");
    }

    @Test
    public void missingIdsAndEmptyItemsAreRejected() {
        assertNull(GetVehicleLocationsV5.vehicleIds(new String[0], null));
        assertNull(GetVehicleLocationsV5.vehicleIds(new String[0], "A,,B"));
        assertNull(GetVehicleLocationsV5.vehicleIds(new String[] {"A", " "}, "B"));
    }

    private String exampleOutput(List<String> ids) throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (VehiclesManagerV5 manager = http.install(new VehiclesManagerV5(MockHttp.API_KEY));
                PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8.name())) {
            GetVehicleLocationsV5.printLocations(manager, ids, out);
        }
        return bytes.toString(StandardCharsets.UTF_8.name());
    }
}
