package com.route4me.sdk.examples.schedules;

import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.schedules.SchedulesManager;
import com.route4me.sdk.services.schedules.StatusResponse;
import java.io.IOException;

/**
 * Removes all schedule links from the specified route and keeps the route itself.
 * Set {@code ROUTE_ID} and {@code R4M_API_KEY} for a test account.
 * Use {@link SchedulesManager#deleteRouteSchedule} for this operation. In SDK 2.0.0 the similarly named
 * {@code deleteRouteScheduleItems} can delete the route itself.
 */
public class DeleteRouteSchedule {
    public static void main(String[] args) {
        String routeId = ScheduleExampleInput.requiredId("ROUTE_ID");
        if (routeId == null) {
            return;
        }
        String apiKey = System.getenv("R4M_API_KEY");
        if (apiKey == null || apiKey.trim().isEmpty()) {
            System.err.println("Set R4M_API_KEY to your Route4Me API key.");
            return;
        }
        try (SchedulesManager manager = new SchedulesManager(apiKey)) {
            if (removeSchedule(manager, routeId)) {
                System.out.println("All schedule links removed from the route.");
            } else {
                System.err.println("The API did not confirm schedule removal.");
            }
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }

    /** Returns true only when the service confirms removal of the schedule link. */
    static boolean removeSchedule(SchedulesManager manager, String routeId) throws APIException {
        StatusResponse response = manager.deleteRouteSchedule(routeId);
        return response != null && Boolean.TRUE.equals(response.getStatus());
    }
}
