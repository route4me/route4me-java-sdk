package com.route4me.sdk.examples.schedules;

import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.schedules.SchedulesManager;
import java.io.IOException;

/**
 * Reads a route's schedule with {@link SchedulesManager#getRouteSchedule}. Set {@code ROUTE_ID} to the route to read
 * and {@code R4M_API_KEY} to the test account's key.
 */
public class GetRouteSchedule {
    public static void main(String[] args) {
        String routeId = ScheduleExampleInput.requiredId("ROUTE_ID");
        if (routeId == null) {
            return;
        }
        try (SchedulesManager manager = new SchedulesManager(System.getenv("R4M_API_KEY"))) {
            System.out.println(manager.getRouteSchedule(routeId));
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }
}
