package com.route4me.sdk.examples.schedules;

import com.route4me.sdk.services.schedules.GetRouteScheduleCopiesRequest;
import com.route4me.sdk.services.schedules.RouteScheduleCopiesResponse;
import com.route4me.sdk.services.schedules.SchedulesManager;
import com.route4me.sdk.testsupport.MockHttp;
import java.time.LocalDate;
import java.util.Collections;
import org.junit.Rule;
import org.junit.Test;

import static com.route4me.sdk.testsupport.MockHttp.json;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class ChangeScheduleTest {
    private static final String BASE = "/modules/api/v5.0/recurring-routes";
    private static final String LINK = json("{'data':[{'route_id':'R1','schedule_uid':'OLD',"
            + "'member_id':3000000001,'vehicle_id':'V1'}]}");
    private static final String TARGET = json("{'data':[{'schedule_uid':'NEW'}]}");

    @Rule
    public final MockHttp http = new MockHttp();

    @Test
    public void renameSendsOnlyName() throws Exception {
        http.respond(200, TARGET);
        try (SchedulesManager manager = http.install(new SchedulesManager(MockHttp.API_KEY))) {
            UpdateSchedule.rename(manager, "NEW", "Morning");
        }
        http.request().assertMethod("PUT").assertJson("name", "Morning");
        assertEquals(Collections.singleton("name"), http.request().jsonKeys());
    }

    @Test
    public void replacementKeepsAssignmentsAndOmitsOldScheduleId() throws Exception {
        http.respond(200, LINK).respond(200, LINK);
        try (SchedulesManager manager = http.install(new SchedulesManager(MockHttp.API_KEY))) {
            ReplaceRouteSchedule.replace(manager, "R1", LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 31));
        }
        http.request(0).assertMethod("GET");
        http.request(1).assertMethod("PUT").assertPath(BASE + "/route-schedules/replace/R1")
                .assertJsonLacks("schedule_uid").assertJson("member_id", 3000000001L).assertJson("vehicle_id", "V1");
    }

    @Test
    public void switchValidatesTargetAndRemovesTheOldLinkBeforeAddingTheNewOne() throws Exception {
        http.respond(200, LINK).respond(200, TARGET).respond(200, json("{'status':true}")).respond(200, TARGET);
        try (SchedulesManager manager = http.install(new SchedulesManager(MockHttp.API_KEY))) {
            UpdateRouteSchedule.switchSchedule(manager, "R1", "NEW");
        }
        http.request(1).assertMethod("GET").assertPath(BASE + "/schedules/NEW");
        http.request(2).assertMethod("DELETE").assertPath(BASE + "/route-schedules/R1");
        http.request(3).assertMethod("POST").assertPath(BASE + "/route-schedules")
                .assertJson("route_id", "R1").assertJson("schedule_uid", "NEW")
                .assertJson("member_id", 3000000001L).assertJson("vehicle_id", "V1");
    }

    @Test
    public void switchStopsOnMissingTargetOrUnconfirmedDeletion() throws Exception {
        http.respond(200, LINK).respond(200, json("{'data':[]}"));
        http.respond(200, LINK).respond(200, TARGET).respond(200, json("{'status':false}"));
        try (SchedulesManager manager = http.install(new SchedulesManager(MockHttp.API_KEY))) {
            http.expectApiException(() -> UpdateRouteSchedule.switchSchedule(manager, "R1", "NEW"));
            assertEquals(2, http.requestCount());
            http.expectApiException(() -> UpdateRouteSchedule.switchSchedule(manager, "R1", "NEW"));
            assertEquals(5, http.requestCount());
        }
    }

    @Test
    public void emptyArrayMeansNoCopies() throws Exception {
        http.respond(200, "[]").respond(200, "[1]");
        GetRouteScheduleCopiesRequest request = new GetRouteScheduleCopiesRequest();
        request.setRouteId("R1");
        try (SchedulesManager manager = http.install(new SchedulesManager(MockHttp.API_KEY))) {
            RouteScheduleCopiesResponse result = manager.getRouteScheduleCopies(request);
            assertEquals("R1", result.getParentRouteId());
            assertTrue(result.getScheduledRoutes().isEmpty());
            http.expectApiException(() -> manager.getRouteScheduleCopies(request));
        }
    }
}
