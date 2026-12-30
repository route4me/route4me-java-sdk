package com.route4me.sdk.examples.optimizationprofile;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.optimizationprofile.OptimizationProfileManager;
import com.route4me.sdk.services.optimizationprofile.OptimizationProfileSaveEntities;
import com.route4me.sdk.services.optimizationprofile.OptimizationProfileSaveEntitiesItem;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

/**
 * Saves edited optimization profile entities with {@link OptimizationProfileManager#saveEntities}. Set
 * {@code OPTIMIZATION_PROFILE_ENTITIES_FILE} to a UTF-8 JSON file containing an {@code items} array, using the
 * existing IDs, GUIDs and parts returned by {@link OptimizationProfileManager#getEntities}. Edit the desired part
 * data in that file before running this example on a test account; it sends those entities to the save endpoint.
 */
public class SaveOptimizationProfileEntities {
    public static void main(String[] args) {
        String file = System.getenv("OPTIMIZATION_PROFILE_ENTITIES_FILE");
        if (file == null || file.trim().isEmpty()) {
            System.err.println("Set OPTIMIZATION_PROFILE_ENTITIES_FILE to the JSON file of edited entities"
                    + " from a test account; this example saves them.");
            return;
        }
        String apiKey = System.getenv("R4M_API_KEY");
        try (Reader reader = Files.newBufferedReader(Paths.get(file.trim()), StandardCharsets.UTF_8);
                OptimizationProfileManager manager = new OptimizationProfileManager(apiKey)) {
            OptimizationProfileSaveEntities request = new Gson().fromJson(reader,
                    OptimizationProfileSaveEntities.class);
            if (request == null || request.getItems() == null || request.getItems().isEmpty()) {
                System.err.println("The JSON file must contain a nonempty items array; nothing was sent.");
                return;
            }
            for (OptimizationProfileSaveEntitiesItem item : request.getItems()) {
                if (item == null || item.getId() == null || item.getId().trim().isEmpty()
                        || item.getParts() == null || item.getParts().isEmpty()) {
                    System.err.println("Every item needs its existing id and parts; nothing was sent.");
                    return;
                }
            }
            OptimizationProfileSaveEntities saved = manager.saveEntities(request);
            if (saved == null || saved.getItems() == null) {
                System.out.println("The save request completed without an items list.");
                return;
            }
            System.out.println("Returned entities: " + saved.getItems().size());
        } catch (APIException | IOException | JsonParseException e) {
            e.printStackTrace();
        }
    }
}
