package com.route4me.sdk.examples.driverreview;

import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.driverreview.DriverReview;
import com.route4me.sdk.services.driverreview.DriverReviewManager;
import com.route4me.sdk.services.driverreview.DriverReviewResponse;
import java.io.IOException;

/**
 * Updates a driver review with {@link DriverReviewManager#updateDriverReview}. Set {@code RATING_ID} to a review
 * in a test account and {@code DRIVER_REVIEW_TEXT} to its new text. The example reads the review first and
 * retains its tracking number and rating.
 */
public class UpdateDriverReview {
    public static void main(String[] args) {
        String ratingId = System.getenv("RATING_ID");
        String text = System.getenv("DRIVER_REVIEW_TEXT");
        if (ratingId == null || ratingId.trim().isEmpty() || text == null || text.trim().isEmpty()) {
            System.err.println("Set RATING_ID to a driver review in a test account and DRIVER_REVIEW_TEXT to its"
                    + " new text; this example updates the review.");
            return;
        }
        try (DriverReviewManager manager = new DriverReviewManager(System.getenv("R4M_API_KEY"))) {
            DriverReviewResponse current = manager.getDriverReviewById(ratingId.trim());
            if (current == null || current.getData() == null) {
                System.err.println("The current driver review is required before updating its text.");
                return;
            }
            DriverReview change = new DriverReview();
            change.setTrackingNumber(current.getData().getTrackingNumber());
            change.setRating(current.getData().getRating());
            change.setReview(text);
            DriverReviewResponse response = manager.updateDriverReview(ratingId.trim(), change);
            if (response == null || response.getData() == null) {
                System.out.println("The update response did not contain a driver review.");
                return;
            }
            System.out.println(response.getData());
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }
}
