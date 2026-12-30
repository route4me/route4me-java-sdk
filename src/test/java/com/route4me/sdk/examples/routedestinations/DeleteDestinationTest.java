package com.route4me.sdk.examples.routedestinations;

import com.route4me.sdk.services.routedestinations.RouteDestinationsManager;
import com.route4me.sdk.testsupport.MockHttp;
import org.junit.Rule;
import org.junit.Test;

import static com.route4me.sdk.testsupport.MockHttp.json;
import static org.junit.Assert.assertEquals;

public class DeleteDestinationTest {
    @Rule
    public final MockHttp http = new MockHttp();

    @Test
    public void exampleRequiresConfirmationForTheRequestedStop() throws Exception {
        http.respond(200, json("{'deleted':true,'route_destination_id':5002}"));
        http.respond(200, json("{'deleted':false,'route_destination_id':5002}"));
        http.respond(200, json("{'deleted':true,'route_destination_id':5003}"));
        http.respondWithoutBody(204);
        String unconfirmed = "The API did not confirm deletion of destination 5002";
        try (RouteDestinationsManager manager = http.install(new RouteDestinationsManager(MockHttp.API_KEY))) {
            assertEquals("Deleted destination 5002", DeleteDestination.delete(manager, 5002L));
            assertEquals(unconfirmed, DeleteDestination.delete(manager, 5002L));
            assertEquals(unconfirmed, DeleteDestination.delete(manager, 5002L));
            assertEquals(unconfirmed, DeleteDestination.delete(manager, 5002L));
        }
    }
}
