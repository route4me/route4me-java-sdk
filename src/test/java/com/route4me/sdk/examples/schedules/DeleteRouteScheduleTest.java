package com.route4me.sdk.examples.schedules;

import com.route4me.sdk.services.schedules.SchedulesManager;
import com.route4me.sdk.testsupport.MockHttp;
import org.junit.Rule;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class DeleteRouteScheduleTest {
    @Rule
    public final MockHttp http = new MockHttp();

    @Test
    public void removesOnlyTheScheduleLink() throws Exception {
        http.respond(200, MockHttp.json("{'status':true}"));
        try (SchedulesManager manager = http.install(new SchedulesManager(MockHttp.API_KEY))) {
            assertTrue(DeleteRouteSchedule.removeSchedule(manager, "ROUTE-A1"));
        }
        http.request().assertEndpoint("DELETE", "wh.route4me.com",
                "/modules/api/v5.0/recurring-routes/route-schedules/ROUTE-A1").assertNoBody().assertApiKeyAsBearer();
    }

    @Test
    public void doesNotReportSuccessForFalseStatus() throws Exception {
        http.respond(200, MockHttp.json("{'status':false}"));
        try (SchedulesManager manager = http.install(new SchedulesManager(MockHttp.API_KEY))) {
            assertFalse(DeleteRouteSchedule.removeSchedule(manager, "ROUTE-A1"));
        }
    }

    @Test
    public void doesNotReportSuccessForAnEmptyResponse() throws Exception {
        http.respondWithoutBody(204);
        try (SchedulesManager manager = http.install(new SchedulesManager(MockHttp.API_KEY))) {
            assertFalse(DeleteRouteSchedule.removeSchedule(manager, "ROUTE-A1"));
        }
    }

    @Test
    public void rejectsAnExtraPathSegmentBeforeSending() throws Exception {
        try (SchedulesManager manager = http.install(new SchedulesManager(MockHttp.API_KEY))) {
            http.expectThrows(IllegalArgumentException.class,
                    () -> DeleteRouteSchedule.removeSchedule(manager, "ROUTE-A1/items"));
        }
        http.assertNoRequests();
    }
}
