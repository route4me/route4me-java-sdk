package com.route4me.sdk.examples.telematics;

import com.route4me.sdk.examples.utils.ExampleInput;
import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.telematics.TelematicsDirectoryV5Response;
import com.route4me.sdk.services.telematics.TelematicsDirectoryVendorV5;
import com.route4me.sdk.services.telematics.TelematicsManager;
import java.io.IOException;
import java.util.List;
import java.util.StringJoiner;

/**
 * Compares vendor features and countries with {@link TelematicsManager#compareTelematicsVendorsV5(String)}.
 * Give 1 to 20 positive vendor IDs as arguments or comma-separated {@code TELEMATICS_VENDOR_IDS}, plus
 * {@code R4M_API_KEY}. The example makes one request and prints at most 20 vendors, features and countries.
 */
public class CompareTelematicsVendorsV5 {

    public static void main(String[] args) {
        String text = args.length > 0 ? String.join(",", args) : System.getenv("TELEMATICS_VENDOR_IDS");
        List<Long> ids = ExampleInput.toLongs("TELEMATICS_VENDOR_IDS", text);
        if (ids == null) {
            return;
        }
        if (ids.isEmpty() || ids.size() > 20) {
            System.err.println("Give 1 to 20 vendor IDs as arguments or in TELEMATICS_VENDOR_IDS.");
            return;
        }
        StringJoiner selection = new StringJoiner(",");
        for (Long id : ids) {
            if (id <= 0) {
                System.err.println("Vendor IDs must be positive numbers.");
                return;
            }
            selection.add(id.toString());
        }
        String apiKey = System.getenv("R4M_API_KEY");
        if (apiKey == null || apiKey.trim().isEmpty()) {
            System.err.println("Set R4M_API_KEY to your API key.");
            return;
        }
        try (TelematicsManager manager = new TelematicsManager(apiKey)) {
            TelematicsDirectoryV5Response response = manager.compareTelematicsVendorsV5(selection.toString());
            if (response == null || response.getVendors() == null || response.getVendors().isEmpty()) {
                System.out.println("No vendors returned for the selection.");
                return;
            }
            for (int i = 0; i < Math.min(20, response.getVendors().size()); i++) {
                TelematicsDirectoryVendorV5 vendor = response.getVendors().get(i);
                if (vendor == null) {
                    continue;
                }
                System.out.println(vendor.getId() + " " + vendor.getName());
                if (vendor.getFeatures() != null) {
                    for (int j = 0; j < Math.min(20, vendor.getFeatures().size()); j++) {
                        TelematicsDirectoryVendorV5.Feature feature = vendor.getFeatures().get(j);
                        if (feature != null) {
                            System.out.println("  Feature: " + feature.getName());
                        }
                    }
                }
                if (vendor.getCountries() != null) {
                    for (int j = 0; j < Math.min(20, vendor.getCountries().size()); j++) {
                        TelematicsDirectoryVendorV5.Country country = vendor.getCountries().get(j);
                        if (country != null) {
                            System.out.println("  Country: " + country.getCountryCode());
                        }
                    }
                }
            }
        } catch (APIException | IOException ex) {
            System.err.println("Unable to compare directory vendors: " + ex.getMessage());
        }
    }
}
