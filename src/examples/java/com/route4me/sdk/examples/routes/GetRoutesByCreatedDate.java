package com.route4me.sdk.examples.routes;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.route4me.sdk.examples.utils.ExampleInput;
import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.routing.RouteFilterRequest;
import com.route4me.sdk.services.routing.RoutingManagerV5;
import java.io.IOException;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Collections;

/**
 * Lists routes created in a date range with {@link RoutingManagerV5#getRoutesByFilter}. Set
 * {@code ROUTE_CREATED_START} and {@code ROUTE_CREATED_END} as {@code YYYY-MM-DD}, and {@code ROUTE_TIMEZONE} to
 * the time zone for those dates. The example reads the first page of up to twenty routes.
 */
public class GetRoutesByCreatedDate {
    public static void main(String[] args) {
        LocalDate start = ExampleInput.toDate("ROUTE_CREATED_START", System.getenv("ROUTE_CREATED_START"));
        LocalDate end = ExampleInput.toDate("ROUTE_CREATED_END", System.getenv("ROUTE_CREATED_END"));
        if (start == null || end == null) {
            return;
        }
        if (start.isAfter(end)) {
            System.err.println("ROUTE_CREATED_START must not be after ROUTE_CREATED_END.");
            return;
        }
        String timezone = System.getenv("ROUTE_TIMEZONE");
        if (timezone == null || timezone.trim().isEmpty()) {
            System.err.println("Set ROUTE_TIMEZONE to the dates' time zone, such as America/New_York.");
            return;
        }
        try {
            ZoneId.of(timezone.trim());
        } catch (DateTimeException e) {
            System.err.println("ROUTE_TIMEZONE must be a valid time zone, such as America/New_York.");
            return;
        }
        RouteFilterRequest request = new RouteFilterRequest()
                .setFilters(Collections.<String, Object>singletonMap("created_date",
                        Arrays.asList(start.toString(), end.toString())))
                .setTimezone(timezone.trim())
                .setPage(1)
                .setPerPage(20);
        try (RoutingManagerV5 manager = new RoutingManagerV5(System.getenv("R4M_API_KEY"))) {
            JsonObject result = manager.getRoutesByFilter(request);
            JsonElement data = result == null ? null : result.get("data");
            if (data == null || !data.isJsonArray() || data.getAsJsonArray().size() == 0) {
                System.out.println("No routes matched the creation-date range.");
                return;
            }
            JsonArray routes = data.getAsJsonArray();
            for (JsonElement route : routes) {
                System.out.println(route);
            }
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }
}
