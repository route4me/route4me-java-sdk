package com.route4me.sdk.examples.locations;

import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.locations.LocationManager;
import com.route4me.sdk.services.locations.LocationTypeResource;
import com.route4me.sdk.services.locations.StoreLocationTypeRequest;
import java.io.IOException;

/**
 * Renames a test location type with {@link LocationManager#updateLocationType}. Set {@code LOCATION_TYPE_ID} and
 * {@code LOCATION_TYPE_NAME}; the current description and parent/child flags are retained.
 */
public class UpdateLocationType {
    public static void main(String[] args) {
        String typeId = System.getenv("LOCATION_TYPE_ID");
        String name = System.getenv("LOCATION_TYPE_NAME");
        if (typeId == null || typeId.trim().isEmpty() || name == null || name.trim().isEmpty()) {
            System.err.println("Set LOCATION_TYPE_ID to a test location type and LOCATION_TYPE_NAME to its new name.");
            return;
        }
        try (LocationManager manager = new LocationManager(System.getenv("R4M_API_KEY"))) {
            LocationTypeResource current = manager.getLocationTypeById(typeId.trim());
            if (current == null || current.getIsParentType() == null || current.getIsChildType() == null) {
                System.err.println("The current type and its parent/child flags are required before renaming it.");
                return;
            }
            StoreLocationTypeRequest request = new StoreLocationTypeRequest();
            request.setName(name.trim());
            request.setDescription(current.getDescription());
            request.setIsParentType(current.getIsParentType());
            request.setIsChildType(current.getIsChildType());
            System.out.println(manager.updateLocationType(typeId.trim(), request));
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }
}
