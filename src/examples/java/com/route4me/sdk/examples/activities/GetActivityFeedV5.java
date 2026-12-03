package com.route4me.sdk.examples.activities;

import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.activities.ActivitiesV5;
import com.route4me.sdk.services.activities.ActivityManagerV5;
import com.route4me.sdk.services.activities.ActivityRequestV5;
import com.route4me.sdk.services.activities.ActivityV5;
import java.io.IOException;

/**
 * Reads the first 20 account activities with {@link ActivityManagerV5#getActivities}. Set {@code R4M_API_KEY};
 * optionally set {@code ACTIVITY_QUERY} to search activity messages, {@code ROUTE_ID} to filter by route, and
 * {@code ACTIVITY_TYPE} to filter by an activity type such as {@code user_message}.
 */
public class GetActivityFeedV5 {
    public static void main(String[] args) {
        ActivityRequestV5 request = new ActivityRequestV5().setLimit(20).setOffset(0)
                .setQuery(System.getenv("ACTIVITY_QUERY"))
                .setRouteId(System.getenv("ROUTE_ID"))
                .setType(System.getenv("ACTIVITY_TYPE"));
        try (ActivityManagerV5 manager = new ActivityManagerV5(System.getenv("R4M_API_KEY"))) {
            ActivitiesV5 response = manager.getActivities(request);
            if (response == null) {
                System.out.println("No activity feed returned.");
                return;
            }
            System.out.println("Matching activities: " + response.getTotal());
            if (response.getResults() != null) {
                for (ActivityV5 activity : response.getResults()) {
                    System.out.println(activity.getType() + ": " + activity.getMessage());
                }
            }
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }
}
