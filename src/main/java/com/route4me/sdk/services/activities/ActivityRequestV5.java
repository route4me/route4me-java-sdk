package com.route4me.sdk.services.activities;

import com.route4me.sdk.queryconverter.QueryParameter;
import lombok.Data;
import lombok.experimental.Accessors;

/** Optional filters and paging for the account and route feeds. Null fields are omitted. */
@Data
@Accessors(chain = true)
public class ActivityRequestV5 {
    /** Activity type, including values outside the V4 {@link ActivityType} enum ({@code activity_type}). */
    @QueryParameter("activity_type")
    private String type;

    /** The member associated with the activities ({@code member_id}). */
    @QueryParameter("member_id")
    private Long memberId;

    /** The start of the activity date range, as a Unix timestamp ({@code start}). */
    @QueryParameter("start")
    private Long start;

    /** The end of the activity date range, as a Unix timestamp ({@code end}). */
    @QueryParameter("end")
    private Long end;

    /** Maximum number of activities per page ({@code limit}). */
    @QueryParameter("limit")
    private Integer limit;

    /** Pass the previous page's {@code next_page_cursor} unchanged. Omit it for the first page. */
    @QueryParameter("start_cursor")
    private String startCursor;
}
