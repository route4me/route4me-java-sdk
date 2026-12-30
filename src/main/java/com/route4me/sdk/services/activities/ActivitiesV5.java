package com.route4me.sdk.services.activities;

import com.google.gson.annotations.SerializedName;
import java.util.List;
import lombok.Data;

/** The page of events returned by {@link ActivityManagerV5#getActivities(ActivityRequestV5)}. */
@Data
public class ActivitiesV5 {
    /** The activities in this page ({@code results}). */
    private List<ActivityV5> results;

    /** The number of activities on this page ({@code total}). */
    private Long total;

    /** The cursor for the next page, to send unchanged as {@code start_cursor} when present. */
    @SerializedName("next_page_cursor")
    private String nextPageCursor;
}
