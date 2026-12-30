package com.route4me.sdk.examples.schedules;

import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.schedules.RouteSchedule;
import com.route4me.sdk.services.schedules.RouteScheduleList;
import com.route4me.sdk.services.schedules.RouteScheduleResponseData;
import com.route4me.sdk.services.schedules.Schedule;
import com.route4me.sdk.services.schedules.ScheduleList;
import com.route4me.sdk.services.schedules.SchedulesManager;
import java.io.IOException;

/**
 * Switches a test route from one schedule to another. Set {@code ROUTE_ID}, {@code SCHEDULE_UID}
 * and {@code R4M_API_KEY}. A PUT with a different ID adds another link. Switching requires two requests
 * after validation. If creation fails after deletion, check the route and restore the old link if needed.
 *
 * <p>Verify separately that this test route has exactly one schedule. The lookup returns only one
 * schedule even when there are others, so the example cannot detect a second link. The DELETE
 * removes every schedule link on the route. Only the one returned ID is available for recovery.
 */
public class UpdateRouteSchedule {
    public static void main(String[] args) {
        String routeId = ScheduleExampleInput.requiredId("ROUTE_ID");
        String scheduleUid = ScheduleExampleInput.requiredId("SCHEDULE_UID");
        if (routeId == null || scheduleUid == null) {
            return;
        }
        try (SchedulesManager manager = new SchedulesManager(System.getenv("R4M_API_KEY"))) {
            System.out.println(switchSchedule(manager, routeId, scheduleUid));
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }

    /** Confirm both schedules before removing the old link. */
    static RouteScheduleList switchSchedule(SchedulesManager manager, String routeId, String scheduleUid)
            throws APIException {
        RouteScheduleResponseData current = ScheduleExampleInput.current(manager, routeId);
        if (scheduleUid.equals(current.getScheduleUid())) {
            throw new APIException("The route already uses this schedule.");
        }
        ScheduleList target = manager.getSchedule(scheduleUid);
        if (target == null || target.getData() == null || target.getData().stream()
                .filter(item -> item != null).map(Schedule::getScheduleUid).noneMatch(scheduleUid::equals)) {
            throw new APIException("The new schedule could not be confirmed.");
        }
        RouteSchedule request = new RouteSchedule();
        request.setRouteId(routeId);
        request.setScheduleUid(scheduleUid);
        request.setMemberId(current.getMemberId());
        request.setVehicleId(current.getVehicleId());
        System.out.println("Only the visible schedule ID is available for recovery: " + current.getScheduleUid());
        if (!DeleteRouteSchedule.removeSchedule(manager, routeId)) {
            throw new APIException("The API did not confirm removal of the old link.");
        }
        return manager.createRouteSchedule(request);
    }
}
