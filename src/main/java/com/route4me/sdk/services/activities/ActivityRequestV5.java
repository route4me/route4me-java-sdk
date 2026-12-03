package com.route4me.sdk.services.activities;

import com.route4me.sdk.queryconverter.QueryParameter;
import lombok.Data;
import lombok.experimental.Accessors;

/** The query of {@link ActivityManagerV5#getActivities(ActivityRequestV5)}; null fields are not sent. */
@Data
@Accessors(chain = true)
public class ActivityRequestV5 {
    /** Text to search for in activity messages ({@code query}). */
    @QueryParameter("query")
    private String query;

    /** The route associated with the activities ({@code route_id}). */
    @QueryParameter("route_id")
    private String routeId;

    /** Activity type, including values outside the V4 {@link ActivityType} enum ({@code activity_type}). */
    @QueryParameter("activity_type")
    private String type;

    /** The member associated with the activities ({@code member_id}). */
    @QueryParameter("member_id")
    private Long memberId;

    /** Whether to include team activities ({@code team}, sent as 1 or 0). */
    @QueryParameter("team")
    private Boolean team;

    /** The start of the activity date range, as a Unix timestamp ({@code start}). */
    @QueryParameter("start")
    private Long start;

    /** The end of the activity date range, as a Unix timestamp ({@code end}). */
    @QueryParameter("end")
    private Long end;

    /** Maximum number of activities to return; the API defaults to 30 ({@code limit}). */
    @QueryParameter("limit")
    private Integer limit;

    /** Number of matching activities to skip; the API defaults to 0 ({@code offset}). */
    @QueryParameter("offset")
    private Integer offset;
}
