package com.route4me.sdk.services.activities;

import com.route4me.sdk.queryconverter.QueryParameter;
import lombok.Data;
import lombok.experimental.Accessors;

/** Optional filters and paging for {@link ActivityManagerV5#getRouteActivities}. Null fields are omitted. */
@Data
@Accessors(chain = true)
public class RouteActivityRequestV5 {
    /** Select activities of this type ({@code activity_type}). */
    @QueryParameter("activity_type")
    private String type;

    /** Maximum number of activities per page ({@code limit}). */
    @QueryParameter("limit")
    private Integer limit;

    /** The previous page's {@code next_page_cursor}. Omit it for the first page. */
    @QueryParameter("start_cursor")
    private String startCursor;
}
