package com.route4me.sdk.examples.activities;

import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.activities.ActivitiesV5;
import com.route4me.sdk.services.activities.ActivityManagerV5;
import com.route4me.sdk.services.activities.ActivityRequestV5;
import com.route4me.sdk.services.activities.ActivityV5;
import com.route4me.sdk.services.activities.RouteActivityRequestV5;
import java.io.IOException;

/**
 * Reads up to two pages of account activities with {@link ActivityManagerV5#getActivities}.
 * Set {@code R4M_API_KEY}. Optionally set {@code ROUTE_ID} to read one route's feed with
 * {@link ActivityManagerV5#getRouteActivities} or {@code ACTIVITY_TYPE} to select an activity type.
 */
public class GetActivityFeedV5 {
    public static void main(String[] args) {
        String apiKey = System.getenv("R4M_API_KEY");
        if (apiKey == null || apiKey.trim().isEmpty()) {
            System.err.println("Set R4M_API_KEY to your Route4Me API key.");
            return;
        }
        String routeId = System.getenv("ROUTE_ID");
        if (routeId != null && routeId.trim().isEmpty()) {
            System.err.println("Supply a route ID or unset ROUTE_ID to read the account feed.");
            return;
        }
        String type = System.getenv("ACTIVITY_TYPE");
        String cursor = null;
        try (ActivityManagerV5 manager = new ActivityManagerV5(apiKey)) {
            for (int page = 1; page <= 2; page++) {
                ActivitiesV5 response;
                if (routeId == null) {
                    ActivityRequestV5 account = new ActivityRequestV5().setLimit(20).setType(type);
                    response = manager.getActivities(account.setStartCursor(cursor));
                } else {
                    RouteActivityRequestV5 route = new RouteActivityRequestV5().setLimit(20).setType(type);
                    response = manager.getRouteActivities(routeId.trim(), route.setStartCursor(cursor));
                }
                if (response == null || response.getResults() == null) {
                    System.out.println("No activity feed returned.");
                    return;
                }
                System.out.println("Activities on page " + page + ": " + response.getTotal());
                for (ActivityV5 activity : response.getResults()) {
                    if (activity != null) {
                        System.out.println(activity.getType() + ": " + activity.getMessage());
                    }
                }
                String next = response.getNextPageCursor();
                if (next == null || next.isEmpty() || next.equals(cursor)) {
                    break;
                }
                cursor = next;
            }
        } catch (APIException | IOException | IllegalArgumentException e) {
            System.err.println("Could not read the activity feed. Check the route ID and account access.");
        }
    }
}
