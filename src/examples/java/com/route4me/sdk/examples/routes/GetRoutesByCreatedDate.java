package com.route4me.sdk.examples.routes;

import com.route4me.sdk.examples.utils.ExampleInput;
import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.routing.RouteListRequest;
import com.route4me.sdk.services.routing.RoutingManagerV5;
import com.route4me.sdk.services.routing.search.RouteData;
import com.route4me.sdk.services.routing.search.RouteSearchResult;
import java.io.IOException;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Collections;

/**
 * Lists up to twenty routes created in a date range with {@link RoutingManagerV5#getRoutes}.
 * Set {@code R4M_API_KEY} and {@code ROUTE_TIMEZONE}. Supply {@code ROUTE_CREATED_START} and
 * {@code ROUTE_CREATED_END} as {@code YYYY-MM-DD} dates in that time zone.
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
        String apiKey = System.getenv("R4M_API_KEY");
        if (apiKey == null || apiKey.trim().isEmpty()) {
            System.err.println("Set R4M_API_KEY to your API key.");
            return;
        }
        try (RoutingManagerV5 manager = new RoutingManagerV5(apiKey)) {
            RouteSearchResult result = firstPage(manager, start, end, timezone.trim());
            if (result == null || result.getData() == null || result.getData().isEmpty()) {
                System.out.println("No routes matched the creation-date range.");
                return;
            }
            for (RouteData route : result.getData()) {
                if (route != null) {
                    System.out.println(route.getRouteID() + " " + route.getRouteName());
                }
            }
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }

    /** Reads up to twenty routes created in the given date range and time zone. */
    static RouteSearchResult firstPage(RoutingManagerV5 manager, LocalDate start, LocalDate end, String timezone)
            throws APIException {
        RouteListRequest request = new RouteListRequest()
                .setFilters(Collections.<String, Object>singletonMap("created_date",
                        Arrays.asList(start.toString(), end.toString())))
                .setTimezone(timezone)
                .setPage(1)
                .setPerPage(20);
        return manager.getRoutes(request);
    }
}
