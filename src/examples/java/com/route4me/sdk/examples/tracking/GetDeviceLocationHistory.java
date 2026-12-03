package com.route4me.sdk.examples.tracking;

import com.route4me.sdk.examples.utils.ExampleInput;
import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.tracking.DeviceLocationHistoryRequest;
import com.route4me.sdk.services.tracking.DeviceLocationHistoryResponse;
import com.route4me.sdk.services.tracking.TrackingHistory;
import com.route4me.sdk.services.tracking.TrackingManager;
import java.io.IOException;

/**
 * Prints the positions recorded on a route with {@link TrackingManager#getDeviceLocationHistory}.
 * Set {@code ROUTE_ID} to the ID of one of your routes. Set {@code TIME_PERIOD} to {@code today}, {@code yesterday},
 * {@code thismonth}, {@code 7days}, {@code 14days}, {@code 30days}, {@code 60days}, {@code 90days} or {@code all_time}
 * for a named period. For a date range, use {@code TIME_PERIOD=custom} with {@code START_DATE} and {@code END_DATE}
 * as Unix timestamps in seconds. Without these optional settings, this example uses the last two days.
 * The manager requests JSON and returns typed positions for either period mode.
 */
public class GetDeviceLocationHistory {
    public static void main(String[] args) {
        String routeId = System.getenv("ROUTE_ID");
        if (routeId == null || routeId.trim().isEmpty()) {
            System.err.println("Set ROUTE_ID to the ID of one of your routes; this example prints the positions"
                    + " recorded on it.");
            return;
        }
        String apiKey = System.getenv("R4M_API_KEY");
        if (apiKey == null || apiKey.trim().isEmpty()) {
            System.err.println("Set R4M_API_KEY to your API key.");
            return;
        }
        String timePeriod = System.getenv("TIME_PERIOD");
        timePeriod = timePeriod == null || timePeriod.trim().isEmpty() ? "custom" : timePeriod.trim();
        String startInput = System.getenv("START_DATE");
        String endInput = System.getenv("END_DATE");
        DeviceLocationHistoryRequest request = new DeviceLocationHistoryRequest()
                .setRouteId(routeId.trim()).setTimePeriod(timePeriod);
        if ("custom".equals(timePeriod)) {
            long now = System.currentTimeMillis() / 1000L;
            if (startInput == null && endInput == null) {
                request.setStartDate(now - 2L * 24L * 60L * 60L).setEndDate(now);
            } else {
                if (startInput == null || endInput == null) {
                    System.err.println("Set both START_DATE and END_DATE for a custom range.");
                    return;
                }
                Long startDate = ExampleInput.toLong("START_DATE", startInput);
                Long endDate = ExampleInput.toLong("END_DATE", endInput);
                if (startDate == null || endDate == null) {
                    return;
                }
                if (startDate < 0 || endDate < startDate) {
                    System.err.println("Use nonnegative Unix timestamps with END_DATE at or after START_DATE.");
                    return;
                }
                request.setStartDate(startDate).setEndDate(endDate);
            }
        } else if (startInput != null || endInput != null) {
            System.err.println("Use TIME_PERIOD=custom with START_DATE and END_DATE, or unset both dates.");
            return;
        }
        try (TrackingManager manager = new TrackingManager(apiKey)) {
            DeviceLocationHistoryResponse history = manager.getDeviceLocationHistory(request);
            if (history == null || history.getData() == null || history.getData().isEmpty()) {
                System.out.println("No positions returned for the selected period.");
                return;
            }
            for (TrackingHistory point : history.getData()) {
                if (point != null) {
                    System.out.println(point.getFriendlyTimestamp() + ": " + point.getLatitude() + ", "
                            + point.getLongitude());
                }
            }
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }
}
