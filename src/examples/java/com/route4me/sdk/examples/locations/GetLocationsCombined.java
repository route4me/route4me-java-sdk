package com.route4me.sdk.examples.locations;

import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.locations.LocationCombinedRequest;
import com.route4me.sdk.services.locations.LocationCombinedResource;
import com.route4me.sdk.services.locations.LocationFilters;
import com.route4me.sdk.services.locations.LocationManager;
import java.io.PrintStream;

/**
 * Prints the location and column counts for the first page from {@link LocationManager#getLocationsCombined}.
 * Set {@code R4M_API_KEY} and optionally {@code LOCATION_QUERY} to search for matching locations.
 */
public class GetLocationsCombined {
    public static void main(String[] args) {
        String query = System.getenv("LOCATION_QUERY");
        LocationQuery.run(System.getenv("R4M_API_KEY"), System.out, System.err,
                (manager, out) -> printLocations(manager, query, out));
    }

    static void printLocations(LocationManager manager, String query, PrintStream out) throws APIException {
        LocationCombinedRequest request = new LocationCombinedRequest();
        if (query != null && !query.trim().isEmpty()) {
            LocationFilters filters = new LocationFilters();
            filters.setSearchQuery(query);
            request.setFilters(filters);
        }
        request.setPage(1);
        request.setPerPage(10);
        LocationCombinedResource result = manager.getLocationsCombined(request);
        if (result == null || result.getData() == null || result.getData().getItems() == null) {
            out.println("No location data returned.");
            return;
        }
        out.println("Locations on this page: " + result.getData().getItems().size());
        if (result.getConfig() != null && result.getConfig().getColumns() != null) {
            out.println("Configured columns: " + result.getConfig().getColumns().size());
        }
    }
}
