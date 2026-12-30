package com.route4me.sdk.examples.optimizationprofile;

import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.optimizationprofile.OptimizationProfile;
import com.route4me.sdk.services.optimizationprofile.OptimizationProfileCreateRequest;
import com.route4me.sdk.services.optimizationprofile.OptimizationProfileManager;
import java.io.IOException;

/**
 * Renames an optimization profile with {@link OptimizationProfileManager#updateOptimizationProfile}. Set
 * {@code OPTIMIZATION_PROFILE_ID} to a profile of a test account and {@code OPTIMIZATION_PROFILE_NAME} to its new
 * name. The partial update sends only {@code profile_name}, leaving all other settings unchanged.
 */
public class UpdateOptimizationProfile {
    public static void main(String[] args) {
        String profileId = System.getenv("OPTIMIZATION_PROFILE_ID");
        String profileName = System.getenv("OPTIMIZATION_PROFILE_NAME");
        if (profileId == null || profileId.trim().isEmpty()
                || profileName == null || profileName.trim().isEmpty()) {
            System.err.println("Set OPTIMIZATION_PROFILE_ID and OPTIMIZATION_PROFILE_NAME to rename a test profile.");
            return;
        }
        String apiKey = System.getenv("R4M_API_KEY");
        try (OptimizationProfileManager manager = new OptimizationProfileManager(apiKey)) {
            OptimizationProfile updated = renameProfile(manager, profileId.trim(), profileName.trim());
            if (updated == null || updated.getProfileName() == null) {
                System.out.println("The response did not include the updated profile name.");
                return;
            }
            System.out.println("Updated profile " + updated.getProfileName());
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }

    static OptimizationProfile renameProfile(OptimizationProfileManager manager, String profileId, String name)
            throws APIException {
        OptimizationProfileCreateRequest request = new OptimizationProfileCreateRequest();
        request.setProfileName(name);
        return manager.updateOptimizationProfile(profileId, request);
    }
}
