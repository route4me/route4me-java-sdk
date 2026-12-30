package com.route4me.sdk.examples.routes;

import com.route4me.sdk.services.routing.RoutingManager;
import com.route4me.sdk.testsupport.MockHttp;
import org.junit.Rule;
import org.junit.Test;

import static com.route4me.sdk.testsupport.MockHttp.json;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class RouteExamplesTest {
    private static final String HOST = "api.route4me.com";
    private static final String ROUTES = "/api.v4/route.php";
    private static final String ROUTE = json("{'route_id':'R1','addresses':["
            + "{'route_destination_id':5003,'sequence_no':3,'is_depot':false},"
            + "{'route_destination_id':5001,'sequence_no':1,'is_depot':1},"
            + "{'route_destination_id':5002,'sequence_no':2,'is_depot':0},"
            + "{'route_destination_id':5004,'sequence_no':4}]}");

    @Rule
    public final MockHttp http = new MockHttp();

    @Test
    public void resequencingRefusesEitherDepotAndMissingDepotFlagsBeforeWriting() throws Exception {
        http.respondToAll(200, ROUTE);
        String skipped = "Choose two non-depot stops. The route was not changed.";
        try (RoutingManager manager = http.install(new RoutingManager(MockHttp.API_KEY))) {
            assertEquals(skipped, ManuallyResequenceRoute.swap(manager, "R1", 5001L, 5002L));
            assertEquals(skipped, ManuallyResequenceRoute.swap(manager, "R1", 5003L, 5001L));
            assertEquals(skipped, ManuallyResequenceRoute.swap(manager, "R1", 5004L, 5003L));
        }
        assertEquals(3, http.requestCount());
        for (int i = 0; i < 3; i++) {
            http.request(i).assertEndpoint("GET", HOST, ROUTES).assertQuery("route_id", "R1").assertNoBody();
        }
    }

    @Test
    public void resequencingSwapsOnlyTheTwoSelectedStops() throws Exception {
        http.respond(200, ROUTE).respond(200, json("{'route_id':'R1'}"));
        try (RoutingManager manager = http.install(new RoutingManager(MockHttp.API_KEY))) {
            assertEquals("Updated route: R1", ManuallyResequenceRoute.swap(manager, "R1", 5002L, 5003L));
        }
        http.request(1).assertEndpoint("PUT", HOST, ROUTES).assertQuery("route_id", "R1")
                .assertQuery("reoptimize", "0").assertJson("addresses[0].route_destination_id", 5002)
                .assertJson("addresses[0].sequence_no", 3).assertJson("addresses[1].route_destination_id", 5003)
                .assertJson("addresses[1].sequence_no", 2).assertJsonLacks("addresses[2]");
    }

    @Test
    public void searchRequiresFourCharactersAfterTrimming() throws Exception {
        assertNull(SearchRoutes.searchRequest(null));
        assertNull(SearchRoutes.searchRequest("   "));
        assertNull(SearchRoutes.searchRequest(" abc "));
        assertNull(SearchRoutes.searchRequest("AB\uD83D\uDE80"));
        http.respond(200, "[]");
        try (RoutingManager manager = http.install(new RoutingManager(MockHttp.API_KEY))) {
            manager.getRoutes(SearchRoutes.searchRequest(" West "));
        }
        http.request().assertEndpoint("GET", HOST, ROUTES).assertQuery("query", "West").assertQuery("limit", "10");
    }
}
