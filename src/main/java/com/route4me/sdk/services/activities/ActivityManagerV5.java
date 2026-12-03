package com.route4me.sdk.services.activities;

import com.route4me.sdk.Manager;
import com.route4me.sdk.RequestMethod;
import com.route4me.sdk.exception.APIException;

/** Reads the account activity feed through the V5 API on {@code wh.route4me.com}. */
public class ActivityManagerV5 extends Manager {
    private static final String ACTIVITY_FEED_EP = V5_BASE + "/activity/feed";

    /**
     * Creates a manager that sends its requests with an API key.
     *
     * @param apiKey the Route4Me API key, sent as a bearer token
     */
    public ActivityManagerV5(String apiKey) {
        super(apiKey);
    }

    /**
     * Reads activities: {@code GET https://wh.route4me.com/modules/api/v5.0/activity/feed}, with the request as
     * query parameters. The {@code query} filter searches activity messages.
     *
     * @param request the search text, type, route, member, period and page; {@code null} sends no filters
     * @return the activities and their total count; {@code null} when the response body is empty
     * @throws APIException if the request fails, the server answers with an error status or the answer cannot be parsed
     */
    public ActivitiesV5 getActivities(ActivityRequestV5 request) throws APIException {
        return this.makeJSONRequest(RequestMethod.GET, v5Builder(ACTIVITY_FEED_EP), request, ActivitiesV5.class);
    }
}
