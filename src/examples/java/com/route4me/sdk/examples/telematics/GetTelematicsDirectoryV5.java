package com.route4me.sdk.examples.telematics;

import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.telematics.TelematicsDirectoryV5Response;
import com.route4me.sdk.services.telematics.TelematicsDirectoryVendorV5;
import com.route4me.sdk.services.telematics.TelematicsManager;
import java.io.IOException;

/**
 * Lists the published V5 directory with {@link TelematicsManager#getTelematicsDirectoryV5()}.
 * Reads {@code R4M_API_KEY}, makes one request, and prints at most 20 vendors. This list contract does not
 * expose pagination; use {@code SearchIntegratedTelematicsDirectoryV5} for a paged search.
 */
public class GetTelematicsDirectoryV5 {

    public static void main(String[] args) {
        String apiKey = System.getenv("R4M_API_KEY");
        if (apiKey == null || apiKey.trim().isEmpty()) {
            System.err.println("Set R4M_API_KEY to your API key.");
            return;
        }
        try (TelematicsManager manager = new TelematicsManager(apiKey)) {
            TelematicsDirectoryV5Response response = manager.getTelematicsDirectoryV5();
            if (response == null || response.getVendors() == null || response.getVendors().isEmpty()) {
                System.out.println("No vendors returned.");
                return;
            }
            for (int i = 0; i < Math.min(20, response.getVendors().size()); i++) {
                TelematicsDirectoryVendorV5 vendor = response.getVendors().get(i);
                if (vendor != null) {
                    System.out.println(vendor.getId() + " " + vendor.getName() + ": integrated "
                            + vendor.getIsIntegrated() + ", size " + vendor.getSize());
                }
            }
        } catch (APIException | IOException ex) {
            System.err.println("Unable to list the vendor directory: " + ex.getMessage());
        }
    }
}
