package com.route4me.sdk.examples.schedules;

import com.route4me.sdk.examples.utils.ExampleInput;
import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.schedules.ReplaceRouteScheduleRequest;
import com.route4me.sdk.services.schedules.RouteScheduleResponse;
import com.route4me.sdk.services.schedules.RouteScheduleResponseData;
import com.route4me.sdk.services.schedules.SchedulesManager;
import java.io.IOException;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Replaces a route's recurrence with weekdays in UTC through {@link SchedulesManager#replaceRouteSchedule}. Set
 * {@code ROUTE_ID}, {@code START_DATE}, {@code END_DATE} and {@code R4M_API_KEY}
 * for a test account.
 * Dates use {@code YYYY-MM-DD}. This replaces the old schedule and future route copies.
 *
 * <p>Use a test route with an assigned driver, a vehicle and exactly one schedule that no other
 * route uses. Verify that separately before running this example. The lookup returns only one
 * schedule even when several are linked. Replacement deletes all of the route's schedules,
 * so other routes also lose any shared schedules. The old blacklist and advance intervals are lost.
 */
public class ReplaceRouteSchedule {
    public static void main(String[] args) {
        String routeId = ScheduleExampleInput.requiredId("ROUTE_ID");
        LocalDate start = ExampleInput.toDate("START_DATE", System.getenv("START_DATE"));
        LocalDate end = ExampleInput.toDate("END_DATE", System.getenv("END_DATE"));
        if (routeId == null || start == null || end == null) {
            return;
        }
        if (end.isBefore(start)) {
            System.err.println("END_DATE must be on or after START_DATE.");
            return;
        }
        try (SchedulesManager manager = new SchedulesManager(System.getenv("R4M_API_KEY"))) {
            System.out.println(replace(manager, routeId, start, end));
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }

    /** Retain the assignments while replacing the recurrence with a new schedule. */
    static RouteScheduleResponse replace(SchedulesManager manager, String routeId, LocalDate start, LocalDate end)
            throws APIException {
        RouteScheduleResponseData link = ScheduleExampleInput.current(manager, routeId);
        ReplaceRouteScheduleRequest request = new ReplaceRouteScheduleRequest();
        request.setMemberId(link.getMemberId());
        request.setVehicleId(link.getVehicleId());
        request.setName("Replacement weekday schedule");
        request.setTimezone("UTC");
        request.setScheduleData(weekdays(start, end));
        request.setSync(false);
        return manager.replaceRouteSchedule(routeId, request);
    }

    /** Builds a weekly recurrence from Monday through Friday, bounded by the caller's dates. */
    private static List<Map<String, Object>> weekdays(LocalDate start, LocalDate end) {
        Map<String, Object> weekly = new LinkedHashMap<>();
        weekly.put("every", 1);
        weekly.put("weekdays", Arrays.asList(1, 2, 3, 4, 5));
        Map<String, Object> until = new LinkedHashMap<>();
        until.put("mode", "date");
        until.put("untilDate", end.toString());
        Map<String, Object> rule = new LinkedHashMap<>();
        rule.put("enabled", true);
        rule.put("mode", "weekly");
        rule.put("weekly", weekly);
        rule.put("from", start.toString());
        rule.put("to", until);
        return Collections.singletonList(rule);
    }
}
