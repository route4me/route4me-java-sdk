package com.route4me.sdk.examples.locations;

import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.locations.LocationManager;
import java.io.IOException;
import java.io.PrintStream;

/** Runs a location query only when the example has an API key. */
@FunctionalInterface
interface LocationQuery {
    /**
     * Runs one example with an open manager.
     *
     * @param manager the authenticated location manager
     * @param out where to display the result
     * @throws APIException if the request fails
     */
    void execute(LocationManager manager, PrintStream out) throws APIException;

    /**
     * Checks the required setting and closes the manager after the query.
     *
     * @param apiKey the value of R4M_API_KEY
     * @param out the result stream
     * @param err the error stream
     * @param query the example to run
     */
    static void run(String apiKey, PrintStream out, PrintStream err, LocationQuery query) {
        if (apiKey == null || apiKey.trim().isEmpty()) {
            err.println("Set R4M_API_KEY to your Route4Me API key.");
            return;
        }
        try (LocationManager manager = new LocationManager(apiKey)) {
            query.execute(manager, out);
        } catch (APIException e) {
            err.println(e.getStatusCode() > 0 ? "Location query failed with HTTP " + e.getStatusCode() + "."
                    : "Could not complete the location query.");
        } catch (IOException e) {
            err.println("Could not close the location manager.");
        }
    }
}
