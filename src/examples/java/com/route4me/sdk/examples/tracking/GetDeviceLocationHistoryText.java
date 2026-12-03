package com.route4me.sdk.examples.tracking;

import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.tracking.DeviceLocationHistoryRequest;
import com.route4me.sdk.services.tracking.TrackingManager;
import java.io.IOException;

/**
 * Prints today's route history in the requested format with {@link TrackingManager#getDeviceLocationHistoryText}.
 * Set {@code ROUTE_ID} and {@code R4M_API_KEY}, and set {@code TRACKING_FORMAT} to {@code json}, {@code xml},
 * {@code csv} or {@code txt}. The returned text is printed without adding or removing line breaks.
 */
public class GetDeviceLocationHistoryText {
    public static void main(String[] args) {
        String routeId = System.getenv("ROUTE_ID");
        if (routeId == null || routeId.trim().isEmpty()) {
            System.err.println("Set ROUTE_ID to the route whose history to read.");
            return;
        }
        String apiKey = System.getenv("R4M_API_KEY");
        if (apiKey == null || apiKey.trim().isEmpty()) {
            System.err.println("Set R4M_API_KEY to your API key.");
            return;
        }
        String format = System.getenv("TRACKING_FORMAT");
        format = format == null ? null : format.trim();
        if (!"json".equals(format) && !"xml".equals(format) && !"csv".equals(format) && !"txt".equals(format)) {
            System.err.println("Set TRACKING_FORMAT to json, xml, csv or txt.");
            return;
        }
        DeviceLocationHistoryRequest request = new DeviceLocationHistoryRequest()
                .setRouteId(routeId.trim()).setTimePeriod("today");
        try (TrackingManager manager = new TrackingManager(apiKey)) {
            System.out.print(manager.getDeviceLocationHistoryText(request, format));
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }
}
