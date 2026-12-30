package com.route4me.sdk.examples.schedules;

import com.route4me.sdk.examples.utils.ExampleInput;
import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.schedules.GetRouteScheduleCopiesRequest;
import com.route4me.sdk.services.schedules.SchedulesManager;
import java.io.IOException;
import java.time.LocalDate;

/**
 * Lists the copies a schedule created from a route with {@link SchedulesManager#getRouteScheduleCopies}. Set
 * {@code ROUTE_ID}, {@code SCHEDULE_UID}, {@code ROUTE_DATE} ({@code YYYY-MM-DD}) and {@code R4M_API_KEY}.
 */
public class GetRouteScheduleCopies {
    public static void main(String[] args) {
        String routeId = ScheduleExampleInput.requiredId("ROUTE_ID");
        String scheduleUid = ScheduleExampleInput.requiredId("SCHEDULE_UID");
        LocalDate routeDate = ExampleInput.toDate("ROUTE_DATE", System.getenv("ROUTE_DATE"));
        if (routeId == null || scheduleUid == null || routeDate == null) {
            return;
        }
        GetRouteScheduleCopiesRequest request = new GetRouteScheduleCopiesRequest();
        request.setRouteId(routeId);
        request.setScheduleId(scheduleUid);
        request.setRouteDate(routeDate.toString());
        try (SchedulesManager manager = new SchedulesManager(System.getenv("R4M_API_KEY"))) {
            System.out.println(manager.getRouteScheduleCopies(request));
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }
}
