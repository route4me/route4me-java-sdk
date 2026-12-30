package com.route4me.sdk.examples.locations;

import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.locations.LocationCombinedRequest;
import com.route4me.sdk.services.locations.LocationExportColumnsResource;
import com.route4me.sdk.services.locations.LocationManager;
import java.io.PrintStream;

/**
 * Lists the column keys, titles and access flags for a location export with
 * {@link LocationManager#getLocationsExportColumns}. Set {@code R4M_API_KEY} to the account's key.
 */
public class GetLocationsExportColumns {
    public static void main(String[] args) {
        LocationQuery.run(System.getenv("R4M_API_KEY"), System.out, System.err,
                GetLocationsExportColumns::printColumns);
    }

    static void printColumns(LocationManager manager, PrintStream out) throws APIException {
        LocationExportColumnsResource[] columns = manager.getLocationsExportColumns(new LocationCombinedRequest());
        if (columns == null || columns.length == 0) {
            out.println("No export columns returned.");
            return;
        }
        for (LocationExportColumnsResource column : columns) {
            if (column != null) {
                out.println(column.getFieldName() + " (" + column.getFieldTitle() + "), allowed: "
                        + column.getAllowed());
            }
        }
    }
}
