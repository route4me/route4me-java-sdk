package com.route4me.sdk.examples.schedules;

import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.schedules.SchedulesManager;
import java.io.IOException;

/**
 * Removes a route's schedule with {@link SchedulesManager#deleteRouteSchedule}. Set {@code ROUTE_ID} and
 * {@code R4M_API_KEY} for a test account: the example deletes that route's schedule link.
 */
public class DeleteRouteSchedule {
    public static void main(String[] args) {
        String routeId = ScheduleExampleInput.requiredId("ROUTE_ID");
        if (routeId == null) {
            return;
        }
        try (SchedulesManager manager = new SchedulesManager(System.getenv("R4M_API_KEY"))) {
            System.out.println(manager.deleteRouteSchedule(routeId));
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }
}
