package com.route4me.sdk.examples.locations;

import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.locations.LocationManager;
import com.route4me.sdk.services.locations.StoreLocationTypeRequest;
import java.io.IOException;

/**
 * Creates a location type with {@link LocationManager#createLocationType}. Set {@code LOCATION_TYPE_NAME},
 * {@code LOCATION_TYPE_IS_PARENT} and {@code LOCATION_TYPE_IS_CHILD}; both flags must be {@code true} or
 * {@code false}. {@code LOCATION_TYPE_DESCRIPTION} is optional. Use a test account: the example creates a type.
 */
public class CreateLocationType {
    public static void main(String[] args) {
        String name = System.getenv("LOCATION_TYPE_NAME");
        if (name == null || name.trim().isEmpty()) {
            System.err.println("Set LOCATION_TYPE_NAME to the name of a new location type in a test account.");
            return;
        }
        Boolean isParent = readFlag("LOCATION_TYPE_IS_PARENT");
        if (isParent == null) {
            return;
        }
        Boolean isChild = readFlag("LOCATION_TYPE_IS_CHILD");
        if (isChild == null) {
            return;
        }
        StoreLocationTypeRequest request = new StoreLocationTypeRequest();
        request.setName(name.trim());
        request.setDescription(System.getenv("LOCATION_TYPE_DESCRIPTION"));
        request.setIsParentType(isParent);
        request.setIsChildType(isChild);
        try (LocationManager manager = new LocationManager(System.getenv("R4M_API_KEY"))) {
            System.out.println(manager.createLocationType(request));
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }

    /** Reads a required flag without interpreting a misspelled value as false. */
    private static Boolean readFlag(String name) {
        String value = System.getenv(name);
        if (value != null) {
            if ("true".equalsIgnoreCase(value.trim())) {
                return Boolean.TRUE;
            }
            if ("false".equalsIgnoreCase(value.trim())) {
                return Boolean.FALSE;
            }
        }
        System.err.println("Set " + name + " to true or false.");
        return null;
    }
}
