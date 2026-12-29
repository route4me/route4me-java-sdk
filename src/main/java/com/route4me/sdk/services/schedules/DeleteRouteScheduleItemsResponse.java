package com.route4me.sdk.services.schedules;

import com.google.gson.annotations.SerializedName;
import lombok.Data;

import java.util.List;

/**
 * The answer of {@code SchedulesManager.deleteRouteScheduleItems}. The API replies with a status
 * ({@code {"status": true}}), so {@code data} is {@code null}. A reply with a list of route schedules
 * ({@code {"data": [...]}}) is read too, and then {@code status} is {@code null}.
 */
@Data
public class DeleteRouteScheduleItemsResponse {
    /** Whether the request succeeded, when the reply is a status ({@code status}). */
    @SerializedName("status")
    private Boolean status;
    /** The route schedules, when the reply is a list of them ({@code data}). */
    @SerializedName("data")
    private List<RouteSchedule> data;
}
