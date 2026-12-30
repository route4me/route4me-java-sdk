package com.route4me.sdk.services.activities;

import com.route4me.sdk.Manager;
import com.route4me.sdk.RequestMethod;
import com.route4me.sdk.exception.APIException;

/** Reads account and route activity feeds through the V5 API on {@code wh.route4me.com}. */
public class ActivityManagerV5 extends Manager {
    private static final String ACTIVITY_FEED_EP = V5_BASE + "/activity-feed";

    /**
     * Creates a manager that sends its requests with an API key.
     *
     * @param apiKey the Route4Me API key, sent as a bearer token
     */
    public ActivityManagerV5(String apiKey) {
        super(apiKey);
    }

    /**
     * Reads the account activity feed with {@code GET /modules/api/v5.0/activity-feed}.
     * To continue, use the response's {@code next_page_cursor} as the next request's {@code start_cursor}.
     *
     * @param request the type, member, period, page size and cursor, or {@code null} for the default first page
     * @return one page of activities, or {@code null} for an empty response body
     * @throws APIException if the request fails, the server answers with an error status or the answer cannot be parsed
     */
    public ActivitiesV5 getActivities(ActivityRequestV5 request) throws APIException {
        return this.makeJSONRequest(RequestMethod.GET, v5Builder(ACTIVITY_FEED_EP), request, ActivitiesV5.class);
    }

    /**
     * Reads one route's activity feed with {@code GET /modules/api/v5.0/activity-feed/{route_id}}.
     * To continue, send the same route ID and the previous page's cursor.
     *
     * @param routeId the route to read
     * @param request the type, member, period, page size and cursor, or {@code null} for the default first page
     * @return one page of activities, or {@code null} for an empty response body
     * @throws IllegalArgumentException if the route ID is blank or invalid as a path segment
     * @throws APIException if the request fails, the server answers with an error status or the reply cannot be parsed
     */
    public ActivitiesV5 getRouteActivities(String routeId, ActivityRequestV5 request) throws APIException {
        if (routeId == null || routeId.trim().isEmpty()) {
            throw new IllegalArgumentException("The route ID is required");
        }
        return this.makeJSONRequest(RequestMethod.GET, v5Builder(ACTIVITY_FEED_EP, routeId),
                request, ActivitiesV5.class);
    }
}
