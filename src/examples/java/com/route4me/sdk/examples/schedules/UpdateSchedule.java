package com.route4me.sdk.examples.schedules;

import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.schedules.Schedule;
import com.route4me.sdk.services.schedules.ScheduleList;
import com.route4me.sdk.services.schedules.SchedulesManager;
import java.io.IOException;

/**
 * Renames a test schedule with {@link SchedulesManager#updateSchedule}. Set {@code SCHEDULE_UID} and
 * {@code SCHEDULE_NAME}. The current recurrence, blacklist, time zone and advance intervals are retained.
 */
public class UpdateSchedule {
    public static void main(String[] args) {
        String scheduleUid = ScheduleExampleInput.requiredId("SCHEDULE_UID");
        String name = System.getenv("SCHEDULE_NAME");
        if (scheduleUid == null) {
            return;
        }
        if (name == null || name.trim().isEmpty()) {
            System.err.println("Set SCHEDULE_NAME to the new name of the test schedule.");
            return;
        }
        try (SchedulesManager manager = new SchedulesManager(System.getenv("R4M_API_KEY"))) {
            ScheduleList response = manager.getSchedule(scheduleUid);
            if (response != null && response.getData() != null) {
                for (Schedule current : response.getData()) {
                    if (current != null && scheduleUid.equals(current.getScheduleUid())) {
                        Schedule request = new Schedule();
                        request.setName(name.trim());
                        request.setScheduleData(current.getScheduleData());
                        request.setScheduleBlacklist(current.getScheduleBlacklist());
                        request.setTimezone(current.getTimezone());
                        request.setAdvanceInterval(current.getAdvanceInterval());
                        request.setAdvanceScheduleIntervalDays(current.getAdvanceScheduleIntervalDays());
                        System.out.println(manager.updateSchedule(scheduleUid, request));
                        return;
                    }
                }
            }
            System.err.println("The selected schedule was not returned; no update was sent.");
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }
}
