package com.route4me.sdk.examples.schedules;

import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.schedules.SchedulesManager;
import java.io.IOException;

/**
 * Deletes a route's schedule items with {@link SchedulesManager#deleteRouteScheduleItems}. Set {@code ROUTE_ID} and
 * {@code R4M_API_KEY} for a test account: the example removes the schedule items of that route.
 */
public class DeleteRouteScheduleItems {
    public static void main(String[] args) {
        String routeId = ScheduleExampleInput.requiredId("ROUTE_ID");
        if (routeId == null) {
            return;
        }
        try (SchedulesManager manager = new SchedulesManager(System.getenv("R4M_API_KEY"))) {
            System.out.println(manager.deleteRouteScheduleItems(routeId));
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }
}
