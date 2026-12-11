package com.route4me.sdk.examples.tracking;

import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.tracking.FindAssetResponse;
import com.route4me.sdk.services.tracking.TrackingManager;
import java.io.IOException;
import java.io.PrintStream;

/**
 * Prints where an order is and its status history, by its tracking number, with {@link TrackingManager#findAsset}.
 * Pass the tracking number of one of your orders as the first argument; without it, the example stops.
 */
public class FindAsset {
    public static void main(String[] args) {
        if (args.length < 1 || args[0].trim().isEmpty()) {
            System.err.println("Pass the tracking number of one of your orders as the first argument; this example"
                    + " prints where the order is.");
            return;
        }
        String apiKey = System.getenv("R4M_API_KEY");
        try (TrackingManager manager = new TrackingManager(apiKey)) {
            printAsset(manager, args[0].trim(), System.out);
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }

    static void printAsset(TrackingManager manager, String tracking, PrintStream out) throws APIException {
        FindAssetResponse asset = manager.findAsset(tracking);
        if (asset == null) {
            out.println("No tracking details were returned.");
            return;
        }
        out.println("Destination: " + asset.getDestinationAddress1() + ", delivered: " + asset.getDelivered());
        if (asset.getStatusHistory() != null) {
            for (FindAssetResponse.StatusHistory status : asset.getStatusHistory()) {
                out.println(status.getUnixTimestamp() + ": " + status.getInfo());
            }
        }
    }
}
