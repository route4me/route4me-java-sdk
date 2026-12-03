package com.route4me.sdk.examples.locations;

import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.locations.LocationCombinedRequest;
import com.route4me.sdk.services.locations.LocationExportColumnsResource;
import com.route4me.sdk.services.locations.LocationManager;
import java.io.IOException;

/**
 * Lists the column keys, titles and access flags for a location export with
 * {@link LocationManager#getLocationsExportColumns}. Set {@code R4M_API_KEY} to the account's key.
 */
public class GetLocationsExportColumns {
    public static void main(String[] args) {
        try (LocationManager manager = new LocationManager(System.getenv("R4M_API_KEY"))) {
            LocationExportColumnsResource[] columns = manager.getLocationsExportColumns(new LocationCombinedRequest());
            if (columns == null) {
                System.out.println("No export columns returned.");
                return;
            }
            for (LocationExportColumnsResource column : columns) {
                System.out.println(column);
            }
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }
}
