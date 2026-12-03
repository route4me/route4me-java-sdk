package com.route4me.sdk.examples.telematics;

import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.telematics.TelematicsDirectoryQueryV5;
import com.route4me.sdk.services.telematics.TelematicsDirectoryV5Response;
import com.route4me.sdk.services.telematics.TelematicsDirectoryVendorV5;
import com.route4me.sdk.services.telematics.TelematicsManager;
import java.io.IOException;

/**
 * Searches integrated vendors with {@link TelematicsManager#searchTelematicsDirectoryV5(TelematicsDirectoryQueryV5)}.
 * Give search text as the first argument or {@code TELEMATICS_SEARCH}, and the key as {@code R4M_API_KEY}.
 * Requests only the first page of 20 results and prints at most 20 entries.
 */
public class SearchIntegratedTelematicsDirectoryV5 {

    public static void main(String[] args) {
        String search = args.length > 0 ? args[0] : System.getenv("TELEMATICS_SEARCH");
        if (search == null || search.trim().isEmpty()) {
            System.err.println("Set TELEMATICS_SEARCH or give search text as the first argument.");
            return;
        }
        TelematicsDirectoryQueryV5 query = new TelematicsDirectoryQueryV5().setSearch(search)
                .setIsIntegrated(true).setPage(1).setPerPage(20);
        String apiKey = System.getenv("R4M_API_KEY");
        if (apiKey == null || apiKey.trim().isEmpty()) {
            System.err.println("Set R4M_API_KEY to your API key.");
            return;
        }
        try (TelematicsManager manager = new TelematicsManager(apiKey)) {
            TelematicsDirectoryV5Response response = manager.searchTelematicsDirectoryV5(query);
            if (response == null || response.getVendors() == null || response.getVendors().isEmpty()) {
                System.out.println("No integrated vendors matched.");
                return;
            }
            for (int i = 0; i < Math.min(20, response.getVendors().size()); i++) {
                TelematicsDirectoryVendorV5 vendor = response.getVendors().get(i);
                if (vendor != null) {
                    System.out.println(vendor.getId() + " " + vendor.getName());
                }
            }
        } catch (APIException | IOException ex) {
            System.err.println("Unable to search the vendor directory: " + ex.getMessage());
        }
    }
}
