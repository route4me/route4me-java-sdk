package com.route4me.sdk.examples.schedules;

import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.schedules.RouteSchedule;
import com.route4me.sdk.services.schedules.SchedulesManager;
import java.io.IOException;

/**
 * Changes which schedule a route uses with {@link SchedulesManager#updateRouteSchedule}. Set {@code ROUTE_ID},
 * {@code SCHEDULE_UID} and {@code R4M_API_KEY} for a test account: the example changes that route's schedule link.
 */
public class UpdateRouteSchedule {
    public static void main(String[] args) {
        String routeId = ScheduleExampleInput.requiredId("ROUTE_ID");
        String scheduleUid = ScheduleExampleInput.requiredId("SCHEDULE_UID");
        if (routeId == null || scheduleUid == null) {
            return;
        }
        RouteSchedule request = new RouteSchedule();
        request.setScheduleUid(scheduleUid);
        try (SchedulesManager manager = new SchedulesManager(System.getenv("R4M_API_KEY"))) {
            System.out.println(manager.updateRouteSchedule(routeId, request));
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }
}
