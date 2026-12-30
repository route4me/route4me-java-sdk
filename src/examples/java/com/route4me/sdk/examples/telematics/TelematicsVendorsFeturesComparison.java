package com.route4me.sdk.examples.telematics;

import com.route4me.sdk.examples.utils.ExampleInput;
import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.telematics.TelematicsManager;
import com.route4me.sdk.services.telematics.TelematicsVendorInfo;
import com.route4me.sdk.services.telematics.TelematicsVendorsV5Request;
import com.route4me.sdk.services.telematics.TelematicsVendorsV5Response;
import java.io.IOException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Compares vendor names, integration status, sizes and websites on the first page returned by
 * {@link TelematicsManager#getTelematicsVendorsV5(TelematicsVendorsV5Request)}. The server selects vendors
 * by their numeric IDs using repeated {@code vendors[]} parameters.
 *
 * <p>Set {@code R4M_API_KEY}. Supply vendor IDs as arguments or as a comma-separated list in
 * {@code TELEMATICS_VENDOR_IDS}.
 */
public class TelematicsVendorsFeturesComparison {

    public static void main(String[] args) {
        String text = args.length > 0 ? String.join(",", args) : System.getenv("TELEMATICS_VENDOR_IDS");
        String source = args.length > 0 ? "The argument list" : "TELEMATICS_VENDOR_IDS";
        List<Long> vendorIds = ExampleInput.toLongs(source, text);
        if (vendorIds == null) {
            return;
        }
        if (vendorIds.isEmpty()) {
            System.err.println("Give numeric vendor IDs as arguments or set TELEMATICS_VENDOR_IDS.");
            return;
        }
        String apiKey = System.getenv("R4M_API_KEY");
        if (apiKey == null || apiKey.trim().isEmpty()) {
            System.err.println("Set R4M_API_KEY to your Route4Me API key.");
            return;
        }
        try (TelematicsManager manager = new TelematicsManager(apiKey)) {
            TelematicsVendorsV5Request request = new TelematicsVendorsV5Request().setVendorIds(vendorIds)
                    .setPage(1).setPerPage(Math.min(500, vendorIds.size()));
            TelematicsVendorsV5Response catalog = manager.getTelematicsVendorsV5(request);
            if (catalog == null || catalog.getData() == null || catalog.getData().isEmpty()) {
                System.out.println("No matching vendors returned.");
                return;
            }
            for (TelematicsVendorInfo vendor : catalog.getData()) {
                if (vendor == null) {
                    continue;
                }
                System.out.println(vendor.getVendorID() + " " + vendor.getName() + ": integrated "
                        + vendor.getIsIntegrated() + ", size " + vendor.getSize() + ", " + vendor.getWebsiteURL());
            }
        } catch (APIException | IOException ex) {
            Logger.getLogger(TelematicsVendorsFeturesComparison.class.getName()).log(Level.SEVERE, ex.toString());
        }
    }
}
