package com.route4me.sdk.examples.telematics;

import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.telematics.TelematicsConnectionV5;
import com.route4me.sdk.services.telematics.TelematicsManager;
import java.io.IOException;

/** Lists the first page of V5 telematics connections using the account's {@code R4M_API_KEY}. */
public class TelematicsGetConnectionsV5 {
    public static void main(String[] args) {
        String apiKey = System.getenv("R4M_API_KEY");
        if (apiKey == null || apiKey.isEmpty()) {
            System.err.println("Set R4M_API_KEY to your Route4Me API key.");
            return;
        }
        try (TelematicsManager manager = new TelematicsManager(apiKey)) {
            TelematicsConnectionV5[] connections = manager.getTelematicsConnectionsV5(null, 1, 25);
            if (connections == null) {
                System.err.println("The response contained no collection.");
                return;
            }
            System.out.println("Connections on the first page: " + connections.length);
        } catch (APIException e) {
            System.err.println("Listing telematics connections failed (HTTP status " + e.getStatusCode() + ").");
        } catch (IOException e) {
            System.err.println("Could not close the telematics client.");
        }
    }
}
