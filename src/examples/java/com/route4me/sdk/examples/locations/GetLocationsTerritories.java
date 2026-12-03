package com.route4me.sdk.examples.locations;

import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.locations.LocationManager;
import com.route4me.sdk.services.locations.LocationTerritoriesRequest;
import java.io.IOException;

/**
 * Lists the first page of territories and their location counts with {@link LocationManager#getLocationsTerritories}.
 * Set {@code R4M_API_KEY}; optionally set {@code TERRITORY_QUERY} to search territories by name.
 */
public class GetLocationsTerritories {
    public static void main(String[] args) {
        LocationTerritoriesRequest request = new LocationTerritoriesRequest();
        request.setTerritoriesPage(1);
        request.setTerritoriesPerPage(10);
        request.setTerritoriesSearchQuery(System.getenv("TERRITORY_QUERY"));
        try (LocationManager manager = new LocationManager(System.getenv("R4M_API_KEY"))) {
            System.out.println(manager.getLocationsTerritories(request));
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }
}
