package com.route4me.sdk.examples.locations;

import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.locations.LocationManager;
import com.route4me.sdk.services.locations.LocationTerritoriesCollection;
import com.route4me.sdk.services.locations.LocationTerritoriesRequest;
import com.route4me.sdk.services.locations.LocationTerritoryResource;
import java.io.PrintStream;

/**
 * Lists the first page of territories and their location counts with {@link LocationManager#getLocationsTerritories}.
 * Set {@code R4M_API_KEY} and optionally {@code TERRITORY_QUERY} to search territories by name.
 */
public class GetLocationsTerritories {
    public static void main(String[] args) {
        String query = System.getenv("TERRITORY_QUERY");
        LocationQuery.run(System.getenv("R4M_API_KEY"), System.out, System.err,
                (manager, out) -> printTerritories(manager, query, out));
    }

    static void printTerritories(LocationManager manager, String query, PrintStream out) throws APIException {
        LocationTerritoriesRequest request = new LocationTerritoriesRequest();
        request.setTerritoriesPage(1);
        request.setTerritoriesPerPage(10);
        if (query != null && !query.trim().isEmpty()) {
            request.setTerritoriesSearchQuery(query);
        }
        LocationTerritoriesCollection territories = manager.getLocationsTerritories(request);
        if (territories == null || territories.getItems() == null || territories.getItems().isEmpty()) {
            out.println("No territories returned.");
            return;
        }
        for (LocationTerritoryResource territory : territories.getItems()) {
            if (territory != null) {
                out.println(territory.getTerritoryName() + ": " + territory.getLocationsCount());
            }
        }
    }
}
