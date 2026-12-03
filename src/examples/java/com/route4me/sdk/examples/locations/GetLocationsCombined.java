package com.route4me.sdk.examples.locations;

import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.locations.LocationCombinedRequest;
import com.route4me.sdk.services.locations.LocationFilters;
import com.route4me.sdk.services.locations.LocationManager;
import java.io.IOException;

/**
 * Reads the first page of address book locations with its configuration through
 * {@link LocationManager#getLocationsCombined}. Set {@code R4M_API_KEY}; optionally set {@code LOCATION_QUERY} to
 * search for matching locations.
 */
public class GetLocationsCombined {
    public static void main(String[] args) {
        LocationFilters filters = new LocationFilters();
        filters.setSearchQuery(System.getenv("LOCATION_QUERY"));
        LocationCombinedRequest request = new LocationCombinedRequest();
        request.setFilters(filters);
        request.setPage(1);
        request.setPerPage(10);
        try (LocationManager manager = new LocationManager(System.getenv("R4M_API_KEY"))) {
            System.out.println(manager.getLocationsCombined(request));
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }
}
