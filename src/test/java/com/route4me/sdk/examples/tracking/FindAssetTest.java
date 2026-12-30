package com.route4me.sdk.examples.tracking;

import com.route4me.sdk.services.tracking.TrackingManager;
import com.route4me.sdk.testsupport.MockHttp;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import org.junit.Rule;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class FindAssetTest {
    @Rule
    public final MockHttp http = new MockHttp();

    @Test
    public void unknownTrackingNumberPrintsAShortMessage() throws Exception {
        for (int status : new int[] {400, 404, 410}) {
            http.respond(status, MockHttp.json("{'error':'Unknown tracking number'}"));

            assertEquals("Tracking details are unavailable (HTTP " + status + ")." + System.lineSeparator(),
                    exampleOutput());
        }
    }

    @Test
    public void goneDoesNotBlameTheTrackingNumberWhenTheEndpointIsDeprecated() throws Exception {
        http.respond(410, MockHttp.json("{'error':'This endpoint is deprecated.'}"));

        assertEquals("Tracking details are unavailable (HTTP 410)." + System.lineSeparator(), exampleOutput());
    }

    @Test
    public void otherFailuresStillPropagate() {
        http.respondWithoutBody(500);

        assertEquals(500, http.expectApiException(this::exampleOutput).getStatusCode());
    }

    @Test
    public void populatedResponsePrintsDestinationAndHistory() throws Exception {
        http.respond(200, MockHttp.json("{'destination_address_1':'Example St','delivered':false,"
                + "'status_history':[{'unix_timestamp':1234,'info':'Picked up'}]}"));

        assertEquals("Destination: Example St, delivered: false" + System.lineSeparator()
                + "1234: Picked up" + System.lineSeparator(), exampleOutput());
    }

    private String exampleOutput() throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (TrackingManager manager = http.install(new TrackingManager(MockHttp.API_KEY));
                PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8.name())) {
            FindAsset.printAsset(manager, "example-tracking-number", out);
        }
        return bytes.toString(StandardCharsets.UTF_8.name());
    }
}
