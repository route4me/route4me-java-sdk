package com.route4me.sdk.examples.addresses;

import com.route4me.sdk.services.routing.RoutingManager;
import com.route4me.sdk.testsupport.MockHttp;
import java.util.Collections;
import org.junit.Rule;
import org.junit.Test;

import static com.route4me.sdk.testsupport.MockHttp.json;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class UpdateAddressVisitStatusTest {
    @Rule
    public final MockHttp http = new MockHttp();

    @Test
    public void visitRequiresAnExplicitBoolean() {
        assertNull(UpdateAddressVisitStatus.readVisited(null));
        assertNull(UpdateAddressVisitStatus.readVisited("yes"));
        assertEquals(Boolean.TRUE, UpdateAddressVisitStatus.readVisited(" TRUE "));
        assertEquals(Boolean.FALSE, UpdateAddressVisitStatus.readVisited("False"));
    }

    @Test
    public void addressUpdateSendsOnlyTheVisitedFlag() throws Exception {
        http.respond(200, json("{'is_visited':false}"));
        try (RoutingManager manager = http.install(new RoutingManager(MockHttp.API_KEY))) {
            assertEquals(Boolean.FALSE, UpdateAddressVisitStatus.update(manager, "R1", 5002L, false).getIsVisited());
        }
        http.request().assertEndpoint("PUT", "api.route4me.com", "/api.v4/address.php")
                .assertQuery("route_id", "R1").assertQuery("route_destination_id", "5002")
                .assertJson("is_visited", false).assertJsonLacks("is_departed");
        assertEquals(Collections.singleton("is_visited"), http.request().jsonKeys());
    }
}
