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
    private static final String FEED_EP = "/modules/api/v5.0/activity-feed";

    @Rule
    public final MockHttp http = new MockHttp();

    /** Returns a manager that sends its requests to the mocked client. */
    private ActivityManagerV5 manager() {
        return http.install(new ActivityManagerV5(MockHttp.API_KEY));
    }

    @Test
    public void getActivitiesSendsFiltersToTheAccountFeed() throws Exception {
        ActivityManagerV5 manager = manager();
        http.respond(200, json("{'results':[{'activity_id':'ACT-1','member_id':1001,"
                + "'activity_timestamp':1761040200.5,'activity_type':'custom-event',"
                + "'activity_message':'Late & arrived',"
                + "'route_id':'ROUTE-1','route_destination_id':5001,'note_id':'NOTE-1',"
                + "'member':{'member_id':1001,'member_first_name':'Sam','member_last_name':'Driver',"
                + "'member_email':'sam@example.com'}}],'total':1}"));
        ActivityRequestV5 request = new ActivityRequestV5().setType("custom-event").setMemberId(1001L)
                .setStart(1761040000L).setEnd(1761040300L).setLimit(20);

        ActivitiesV5 response = manager.getActivities(request);

        http.request().assertEndpoint("GET", HOST, FEED_EP).assertApiKeyAsBearer()
                .assertQuery("activity_type", "custom-event").assertQuery("member_id", "1001")
                .assertQuery("start", "1761040000").assertQuery("end", "1761040300")
                .assertQuery("limit", "20").assertNoQuery("start_cursor")
                .assertNoQuery("query").assertNoQuery("route_id").assertNoQuery("team").assertNoQuery("offset")
                .assertNoBody();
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
    public void missingMembersDoNotDiscardOtherActivitiesOrTheirCursor() throws Exception {
        ActivityManagerV5 manager = manager();
        http.respond(200, json("{'results':[{'member_id':42,'member':[]},{'member':null},"
                + "{'member':{'member_first_name':'Sam'}}],'total':3,'next_page_cursor':'page-two'}"));

        ActivitiesV5 page = manager.getActivities(null);

        assertEquals(3, page.getResults().size());
        assertEquals(Long.valueOf(42), page.getResults().get(0).getMemberId());
        assertNull(page.getResults().get(0).getMember());
        assertNull(page.getResults().get(1).getMember());
        assertEquals("Sam", page.getResults().get(2).getMember().getMemberFirstName());
        assertEquals("page-two", page.getNextPageCursor());
    }

    @Test
    public void nonEmptyMemberArraysStillReportAParseError() {
        ActivityManagerV5 manager = manager();
        http.respond(200, json("{'results':[{'member':[{'member_id':42}]}],'total':1}"));

        http.expectApiException(() -> manager.getActivities(null));
    }

    @Test
    public void omittedFiltersSendNoQuery() throws Exception {
        ActivityManagerV5 manager = manager();
        http.respondToAll(200, json("{'results':[],'total':0}"));

        ActivitiesV5 response = manager.getActivities(null);
        manager.getActivities(new ActivityRequestV5());

        assertTrue(http.request(0).assertEndpoint("GET", HOST, FEED_EP).assertApiKeyAsBearer().assertNoBody()
                .getQueryParameters().isEmpty());
        assertTrue(http.request(1).getQueryParameters().isEmpty());
        assertTrue(response.getResults().isEmpty());
        assertEquals(Long.valueOf(0), response.getTotal());
        assertNull(response.getNextPageCursor());
    }

    @Test
    public void getRouteActivitiesKeepsTheRouteInThePathAndFollowsTheCursor() throws Exception {
        ActivityManagerV5 manager = manager();
        http.respond(200, json("{'results':[{'activity_id':'A'}],'total':1,'next_page_cursor':'a+/b=&c'}"))
                .respond(200, json("{'results':[{'activity_id':'B'}],'total':1,'next_page_cursor':null}"));
        RouteActivityRequestV5 request = new RouteActivityRequestV5().setType("note-insert").setLimit(1);

        ActivitiesV5 first = manager.getRouteActivities("ROUTE-1", request);
        request.setStartCursor(first.getNextPageCursor());
        ActivitiesV5 second = manager.getRouteActivities("ROUTE-1", request);

        http.request(0).assertEndpoint("GET", HOST, FEED_EP + "/ROUTE-1").assertApiKeyAsBearer()
                .assertQuery("activity_type", "note-insert")
                .assertNoQuery("member_id").assertNoQuery("start").assertNoQuery("end")
                .assertQuery("limit", "1").assertNoQuery("route_id").assertNoQuery("start_cursor").assertNoBody();
        http.request(1).assertEndpoint("GET", HOST, FEED_EP + "/ROUTE-1").assertApiKeyAsBearer()
                .assertQuery("activity_type", "note-insert")
                .assertQuery("limit", "1").assertQuery("start_cursor", "a+/b=&c")
                .assertNoQuery("route_id").assertNoQuery("offset").assertNoBody();
        assertEquals(Long.valueOf(1), first.getTotal());
        assertEquals(Long.valueOf(1), second.getTotal());
        assertEquals("A", first.getResults().get(0).getId());
        assertEquals("B", second.getResults().get(0).getId());
        assertNull(second.getNextPageCursor());
    }

    @Test
    public void getRouteActivitiesRefusesMissingOrInvalidRouteIdsBeforeSending() {
        ActivityManagerV5 manager = manager();
        http.expectThrows(IllegalArgumentException.class, () -> manager.getRouteActivities(null, null));
        http.expectThrows(IllegalArgumentException.class, () -> manager.getRouteActivities("  ", null));
        http.expectThrows(IllegalArgumentException.class, () -> manager.getRouteActivities("ROUTE-1/export", null));
        http.assertNoRequests();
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

        http.expectApiException(() -> manager.getActivities(new ActivityRequestV5().setType("example")));
    }
}
