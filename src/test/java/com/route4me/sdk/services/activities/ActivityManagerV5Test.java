package com.route4me.sdk.services.activities;

import com.route4me.sdk.testsupport.MockHttp;
import org.junit.Rule;
import org.junit.Test;

import static com.route4me.sdk.testsupport.MockHttp.json;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** Unit tests for the V5 activity feed, with no live service calls. */
public class ActivityManagerV5Test {
    private static final String HOST = "wh.route4me.com";
    private static final String FEED_EP = "/modules/api/v5.0/activity/feed";

    @Rule
    public final MockHttp http = new MockHttp();

    /** Returns a manager that sends its requests to the mocked client. */
    private ActivityManagerV5 manager() {
        return http.install(new ActivityManagerV5(MockHttp.API_KEY));
    }

    @Test
    public void getActivitiesSendsSearchAndFiltersToTheV5Feed() throws Exception {
        ActivityManagerV5 manager = manager();
        http.respond(200, json("{'results':[{'activity_id':'ACT-1','member_id':1001,"
                + "'activity_timestamp':1761040200.5,'activity_type':'custom-event',"
                + "'activity_message':'Late & arrived',"
                + "'route_id':'ROUTE-1','route_destination_id':5001,'note_id':'NOTE-1',"
                + "'member':{'member_id':1001,'member_first_name':'Sam','member_last_name':'Driver',"
                + "'member_email':'sam@example.com'}}],'total':1}"));
        ActivityRequestV5 request = new ActivityRequestV5().setQuery("Late & arrived").setRouteId("ROUTE-1")
                .setType("custom-event").setMemberId(1001L).setTeam(true).setStart(1761040000L).setEnd(1761040300L)
                .setLimit(20).setOffset(10);

        ActivitiesV5 response = manager.getActivities(request);

        http.request().assertEndpoint("GET", HOST, FEED_EP).assertApiKeyAsBearer()
                .assertQuery("query", "Late & arrived").assertQuery("route_id", "ROUTE-1")
                .assertQuery("activity_type", "custom-event").assertQuery("member_id", "1001")
                .assertQuery("team", "1").assertQuery("start", "1761040000").assertQuery("end", "1761040300")
                .assertQuery("limit", "20").assertQuery("offset", "10").assertNoQuery("type").assertNoBody();
        ActivityV5 activity = response.getResults().get(0);
        assertEquals("ACT-1", activity.getId());
        assertEquals("custom-event", activity.getType());
        assertEquals("Late & arrived", activity.getMessage());
        assertEquals(1761040200.5, activity.getTimestamp().doubleValue(), 0.0);
        assertEquals(Long.valueOf(1001), activity.getMemberId());
        assertEquals("ROUTE-1", activity.getRouteId());
        assertEquals(Long.valueOf(5001), activity.getRouteDestinationId());
        assertEquals("NOTE-1", activity.getNoteId());
        assertEquals("Sam", activity.getMember().getMemberFirstName());
        assertEquals(Long.valueOf(1), response.getTotal());
    }

    @Test
    public void omittedFiltersAreAbsentAndFalseTeamIsPreserved() throws Exception {
        ActivityManagerV5 manager = manager();
        http.respondToAll(200, json("{'results':[],'total':0}"));

        ActivitiesV5 response = manager.getActivities(null);
        manager.getActivities(new ActivityRequestV5().setTeam(false));

        http.request(0).assertEndpoint("GET", HOST, FEED_EP).assertApiKeyAsBearer().assertNoBody()
                .assertNoQuery("query").assertNoQuery("route_id").assertNoQuery("activity_type")
                .assertNoQuery("member_id").assertNoQuery("team").assertNoQuery("start").assertNoQuery("end")
                .assertNoQuery("limit").assertNoQuery("offset");
        http.request(1).assertQuery("team", "0").assertNoQuery("query").assertNoQuery("activity_type");
        assertTrue(response.getResults().isEmpty());
        assertEquals(Long.valueOf(0), response.getTotal());
    }

    @Test
    public void emptyResponseReturnsNull() throws Exception {
        ActivityManagerV5 manager = manager();
        http.respond(204, "");

        assertNull(manager.getActivities(null));
    }

    @Test
    public void errorStatusBecomesApiException() {
        final ActivityManagerV5 manager = manager();
        http.respondWithFixture(406, "error_400.json");

        http.expectApiException(() -> manager.getActivities(new ActivityRequestV5().setQuery("example")));
    }
}
