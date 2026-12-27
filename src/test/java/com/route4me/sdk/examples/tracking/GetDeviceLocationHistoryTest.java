package com.route4me.sdk.examples.tracking;

import com.route4me.sdk.services.tracking.DeviceLocationHistoryRequest;
import com.route4me.sdk.services.tracking.TrackingManager;
import com.route4me.sdk.testsupport.MockHttp;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import org.junit.Rule;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class GetDeviceLocationHistoryTest {
    @Rule
    public final MockHttp http = new MockHttp();

    @Test
    public void namedPeriodOmitsDatesAndPrintsRecordedPositions() throws Exception {
        DeviceLocationHistoryRequest request = GetDeviceLocationHistory.historyRequest(
                " R1 ", " today ", null, null);
        http.respond(200, MockHttp.json("{'data':[null,{'ts_friendly':'12:15','lt':40.5,'lg':-74.5}]}"));

        assertEquals("12:15: 40.5, -74.5" + System.lineSeparator(), exampleOutput(request));
        http.request().assertQuery("route_id", "R1").assertQuery("time_period", "today")
                .assertNoQuery("start_date").assertNoQuery("end_date");
    }

    @Test
    public void customPeriodSendsBothTimestampsAndReportsNoPositions() throws Exception {
        DeviceLocationHistoryRequest request = GetDeviceLocationHistory.historyRequest(
                "R1", "custom", "0", " 30 ");
        http.respondWithoutBody(204);

        assertEquals("No positions returned for the selected period." + System.lineSeparator(),
                exampleOutput(request));
        http.request().assertQuery("time_period", "custom").assertQuery("start_date", "0")
                .assertQuery("end_date", "30");
    }

    @Test
    public void omittedPeriodDefaultsToTwoDaysInSeconds() {
        DeviceLocationHistoryRequest request = GetDeviceLocationHistory.historyRequest("R1", null, null, null);

        assertEquals("custom", request.getTimePeriod());
        assertEquals(Duration.ofDays(2).getSeconds(), request.getEndDate() - request.getStartDate());
    }

    @Test
    public void rejectsIncompleteInvalidOrConflictingDates() {
        assertNull(GetDeviceLocationHistory.historyRequest("R1", "custom", "1", null));
        assertNull(GetDeviceLocationHistory.historyRequest("R1", "custom", null, "3"));
        assertNull(GetDeviceLocationHistory.historyRequest("R1", "custom", "-1", "3"));
        assertNull(GetDeviceLocationHistory.historyRequest("R1", "custom", "3", "1"));
        assertNull(GetDeviceLocationHistory.historyRequest("R1", "custom", "1", "later"));
        assertNull(GetDeviceLocationHistory.historyRequest("R1", "today", "1", "3"));
    }

    private String exampleOutput(DeviceLocationHistoryRequest request) throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (TrackingManager manager = http.install(new TrackingManager(MockHttp.API_KEY));
                PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8.name())) {
            GetDeviceLocationHistory.printHistory(manager, request, out);
        }
        return bytes.toString(StandardCharsets.UTF_8.name());
    }
}
