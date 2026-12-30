package com.route4me.sdk.examples.schedules;

import com.route4me.sdk.examples.utils.ExampleInput;
import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.schedules.RouteScheduleResponse;
import com.route4me.sdk.services.schedules.RouteScheduleResponseData;
import com.route4me.sdk.services.schedules.SchedulesManager;
import java.util.List;

/** Reads the explicit route and schedule targets of these examples. */
final class ScheduleExampleInput {

    private ScheduleExampleInput() {
    }

    /** Check the one visible schedule and its assignments. The lookup cannot reveal additional links. */
    static RouteScheduleResponseData current(SchedulesManager manager, String routeId) throws APIException {
        RouteScheduleResponse response = manager.getRouteSchedule(routeId);
        if (response == null || response.getData() == null || response.getData().size() != 1) {
            throw new APIException("Select a test route with exactly one schedule.");
        }
        RouteScheduleResponseData link = response.getData().get(0);
        if (link == null || !routeId.equals(link.getRouteId()) || link.getScheduleUid() == null
                || link.getMemberId() == null || link.getVehicleId() == null || link.getVehicleId().trim().isEmpty()) {
            throw new APIException("The route, schedule, driver or vehicle could not be confirmed.");
        }
        return link;
    }

    /** Returns one nonempty path ID from the environment, or prints why it cannot be used. */
    static String requiredId(String name) {
        List<String> values = ExampleInput.toList(name, System.getenv(name));
        if (values == null) {
            return null;
        }
        if (values.size() != 1) {
            System.err.println("Set " + name + " to one ID from your test account.");
            return null;
        }
        String value = values.get(0);
        if (".".equals(value) || "..".equals(value) || value.contains("/")
                || value.contains("\\") || value.contains(";")) {
            System.err.println(name + " must be one ID without path separators or semicolons.");
            return null;
        }
        return value;
    }
}
