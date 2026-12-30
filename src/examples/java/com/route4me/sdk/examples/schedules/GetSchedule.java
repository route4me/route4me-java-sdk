package com.route4me.sdk.examples.schedules;

import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.schedules.SchedulesManager;
import java.io.IOException;

/**
 * Reads a schedule by its ID with {@link SchedulesManager#getSchedule}. Set {@code SCHEDULE_UID} to the schedule to
 * read and {@code R4M_API_KEY} to the test account's key.
 */
public class GetSchedule {
    public static void main(String[] args) {
        String scheduleUid = ScheduleExampleInput.requiredId("SCHEDULE_UID");
        if (scheduleUid == null) {
            return;
        }
        try (SchedulesManager manager = new SchedulesManager(System.getenv("R4M_API_KEY"))) {
            System.out.println(manager.getSchedule(scheduleUid));
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }
}
