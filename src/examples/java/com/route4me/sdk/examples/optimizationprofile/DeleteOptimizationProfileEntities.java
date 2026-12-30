package com.route4me.sdk.examples.optimizationprofile;

import com.route4me.sdk.examples.utils.ExampleInput;
import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.optimizationprofile.OptimizationProfileDeleteEntitiesRequest;
import com.route4me.sdk.services.optimizationprofile.OptimizationProfileDeleteEntitiesRequestItem;
import com.route4me.sdk.services.optimizationprofile.OptimizationProfileManager;
import com.route4me.sdk.services.optimizationprofile.OptimizationProfileSaveEntities;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Deletes whole optimization profiles with {@link OptimizationProfileManager#deleteEntities}. Set
 * {@code OPTIMIZATION_PROFILE_IDS_TO_DELETE} to comma-separated profile IDs from a test account.
 * The API skips the default profile.
 */
public class DeleteOptimizationProfileEntities {
    public static void main(String[] args) {
        List<String> ids = ExampleInput.toList("OPTIMIZATION_PROFILE_IDS_TO_DELETE",
                System.getenv("OPTIMIZATION_PROFILE_IDS_TO_DELETE"));
        if (ids == null) {
            return;
        }
        if (ids.isEmpty()) {
            System.err.println("Set OPTIMIZATION_PROFILE_IDS_TO_DELETE to comma-separated test profile IDs."
                    + " This deletes whole optimization profiles. The API skips the default profile.");
            return;
        }
        List<OptimizationProfileDeleteEntitiesRequestItem> items = new ArrayList<>();
        for (String id : ids) {
            OptimizationProfileDeleteEntitiesRequestItem item = new OptimizationProfileDeleteEntitiesRequestItem();
            item.setId(id);
            items.add(item);
        }
        OptimizationProfileDeleteEntitiesRequest request = new OptimizationProfileDeleteEntitiesRequest();
        request.setItems(items);
        String apiKey = System.getenv("R4M_API_KEY");
        try (OptimizationProfileManager manager = new OptimizationProfileManager(apiKey)) {
            System.out.println("Deleting whole optimization profiles. The API skips the default profile.");
            OptimizationProfileSaveEntities result = manager.deleteEntities(request);
            if (result == null || result.getItems() == null) {
                System.out.println("The delete request completed without an items list.");
                return;
            }
            System.out.println("The API returned " + result.getItems().size() + " items.");
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }
}
