package com.route4me.sdk.examples.schedules;

import com.route4me.sdk.examples.utils.ExampleInput;
import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.schedules.SchedulesManager;
import java.io.IOException;
import java.time.LocalDate;

/**
 * Previews the dates on which a route's schedule creates routes with {@link SchedulesManager#getRouteSchedulePreview}.
 * Set {@code ROUTE_ID}, {@code START_DATE}, {@code END_DATE} and {@code R4M_API_KEY}; dates use {@code YYYY-MM-DD}.
 */
public class GetRouteSchedulePreview {
    public static void main(String[] args) {
        String routeId = ScheduleExampleInput.requiredId("ROUTE_ID");
        LocalDate start = ExampleInput.toDate("START_DATE", System.getenv("START_DATE"));
        LocalDate end = ExampleInput.toDate("END_DATE", System.getenv("END_DATE"));
        if (routeId == null || start == null || end == null) {
            return;
        }
        if (end.isBefore(start)) {
            System.err.println("END_DATE must be on or after START_DATE.");
            return;
        }
        try (SchedulesManager manager = new SchedulesManager(System.getenv("R4M_API_KEY"))) {
            System.out.println(manager.getRouteSchedulePreview(routeId, start.toString(), end.toString()));
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }
}
