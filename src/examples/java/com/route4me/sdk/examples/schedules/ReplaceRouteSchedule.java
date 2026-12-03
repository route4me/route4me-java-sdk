package com.route4me.sdk.examples.schedules;

import com.route4me.sdk.examples.utils.ExampleInput;
import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.schedules.ReplaceRouteScheduleRequest;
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
 * {@code ROUTE_ID}, {@code SCHEDULE_UID}, {@code START_DATE}, {@code END_DATE} and {@code R4M_API_KEY}
 * for a test account.
 * Dates use {@code YYYY-MM-DD}. This changes the recurrence of that route; it does not request immediate creation.
 */
public class ReplaceRouteSchedule {
    public static void main(String[] args) {
        String routeId = ScheduleExampleInput.requiredId("ROUTE_ID");
        String scheduleUid = ScheduleExampleInput.requiredId("SCHEDULE_UID");
        LocalDate start = ExampleInput.toDate("START_DATE", System.getenv("START_DATE"));
        LocalDate end = ExampleInput.toDate("END_DATE", System.getenv("END_DATE"));
        if (routeId == null || scheduleUid == null || start == null || end == null) {
            return;
        }
        if (end.isBefore(start)) {
            System.err.println("END_DATE must be on or after START_DATE.");
            return;
        }
        ReplaceRouteScheduleRequest request = new ReplaceRouteScheduleRequest();
        request.setScheduleUid(scheduleUid);
        request.setName("Replacement weekday schedule");
        request.setTimezone("UTC");
        request.setScheduleData(weekdays(start, end));
        request.setSync(false);
        try (SchedulesManager manager = new SchedulesManager(System.getenv("R4M_API_KEY"))) {
            System.out.println(manager.replaceRouteSchedule(routeId, request));
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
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
