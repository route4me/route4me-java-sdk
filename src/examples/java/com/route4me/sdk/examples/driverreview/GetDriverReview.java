package com.route4me.sdk.examples.driverreview;

import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.driverreview.DriverReviewManager;
import com.route4me.sdk.services.driverreview.DriverReviewResponse;
import java.io.IOException;

/**
 * Reads one driver review with {@link DriverReviewManager#getDriverReviewById}. Set {@code RATING_ID} to the ID
 * of a review in your account.
 */
public class GetDriverReview {
    public static void main(String[] args) {
        String ratingId = System.getenv("RATING_ID");
        if (ratingId == null || ratingId.trim().isEmpty()) {
            System.err.println("Set RATING_ID to the ID of a driver review in your account.");
            return;
        }
        try (DriverReviewManager manager = new DriverReviewManager(System.getenv("R4M_API_KEY"))) {
            DriverReviewResponse response = manager.getDriverReviewById(ratingId.trim());
            if (response == null || response.getData() == null) {
                System.out.println("The response did not contain a driver review.");
                return;
            }
            System.out.println(response.getData());
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }
}
