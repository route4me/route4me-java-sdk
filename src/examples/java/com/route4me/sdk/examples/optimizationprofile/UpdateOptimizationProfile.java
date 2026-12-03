package com.route4me.sdk.examples.optimizationprofile;

import com.google.gson.Gson;
import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.optimizationprofile.OptimizationProfile;
import com.route4me.sdk.services.optimizationprofile.OptimizationProfileCreateRequest;
import com.route4me.sdk.services.optimizationprofile.OptimizationProfileManager;
import java.io.IOException;

/**
 * Renames an optimization profile with {@link OptimizationProfileManager#updateOptimizationProfile}. Set
 * {@code OPTIMIZATION_PROFILE_ID} to a profile of a test account and {@code OPTIMIZATION_PROFILE_NAME} to its new
 * name. The example reads the profile first and copies its known settings into the update request.
 */
public class UpdateOptimizationProfile {
    public static void main(String[] args) {
        String profileId = System.getenv("OPTIMIZATION_PROFILE_ID");
        String profileName = System.getenv("OPTIMIZATION_PROFILE_NAME");
        if (profileId == null || profileId.trim().isEmpty()
                || profileName == null || profileName.trim().isEmpty()) {
            System.err.println("Set OPTIMIZATION_PROFILE_ID and OPTIMIZATION_PROFILE_NAME; this example renames"
                    + " the selected profile of a test account.");
            return;
        }
        String apiKey = System.getenv("R4M_API_KEY");
        try (OptimizationProfileManager manager = new OptimizationProfileManager(apiKey)) {
            OptimizationProfile current = manager.getOptimizationProfileById(profileId.trim());
            if (current == null) {
                System.out.println("The response contains no profile; no update was sent.");
                return;
            }
            Gson gson = new Gson();
            OptimizationProfileCreateRequest request = gson.fromJson(gson.toJson(current),
                    OptimizationProfileCreateRequest.class);
            request.setProfileName(profileName.trim());
            OptimizationProfile updated = manager.updateOptimizationProfile(profileId.trim(), request);
            if (updated == null) {
                System.out.println("The update completed without a response body.");
                return;
            }
            System.out.println("Updated profile: " + updated.getProfileName());
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }
}
