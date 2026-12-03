package com.route4me.sdk.services.routing;

import com.google.gson.annotations.SerializedName;
import java.util.List;
import java.util.Map;
import lombok.Data;
import lombok.experimental.Accessors;

/**
 * The JSON body of {@link RoutingManagerV5#getRoutesByFilter}, matching the C# {@code RouteFilterParameters}
 * contract for V5.1. Every field is optional; a {@code null} field is left out. The V5.0 list options
 * {@code query}, {@code group_by}, {@code fields}, {@code exclude_ids} and {@code exist_fields} are not part of
 * this request contract. Use {@code search_query} for search text.
 */
@Data
@Accessors(chain = true)
public class RouteFilterRequest {
    /**
     * Filters keyed by their API names ({@code filters}). Keep each value's documented JSON type: for example,
     * {@code created_date} and {@code schedule_date} are two-element lists of {@code YYYY-MM-DD} strings;
     * {@code route_id} and {@code vehicle_id} are strings; {@code member_id} is a number;
     * {@code approved_to_execute} is a boolean; and {@code trip_distance} is a numeric range. Plural
     * {@code vehicle_ids}, {@code member_ids} and {@code facility_ids} take lists. The map passes these values
     * through unchanged; the server validates filter names and values.
     */
    @SerializedName("filters")
    private Map<String, Object> filters;

    /** Text to search for in the routes ({@code search_query}). */
    @SerializedName("search_query")
    private String searchQuery;

    /** The page number, from 1 ({@code page}). */
    @SerializedName("page")
    private Integer page;

    /** The number of routes per page ({@code per_page}). */
    @SerializedName("per_page")
    private Integer perPage;

    /** Pairs of field name and direction, such as {@code [["created_timestamp", "desc"]]} ({@code order_by}). */
    @SerializedName("order_by")
    private List<List<String>> orderBy;

    /** The time zone of the filter dates, such as {@code America/New_York} ({@code timezone}). */
    @SerializedName("timezone")
    private String timezone;
}
