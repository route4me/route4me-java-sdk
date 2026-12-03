package com.route4me.sdk.services.activities;

import java.util.List;
import lombok.Data;

/** The page of events returned by {@link ActivityManagerV5#getActivities(ActivityRequestV5)}. */
@Data
public class ActivitiesV5 {
    /** The activities in this page ({@code results}). */
    private List<ActivityV5> results;

    /** The total number of activities matching the filters ({@code total}). */
    private Long total;
}
