package com.route4me.sdk.examples.customers;

import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.customers.CustomerFacility;
import com.route4me.sdk.services.customers.CustomerManager;
import com.route4me.sdk.services.customers.CustomerResource;
import com.route4me.sdk.services.customers.CustomerStoreRequest;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Renames a customer with {@link CustomerManager#updateCustomer}. Set {@code CUSTOMER_ID} to a test customer and
 * {@code CUSTOMER_NAME} to its new name. Omitting {@code facility_ids} from the update removes every facility
 * link. Take the IDs from the current {@code facilities} entries. Changes made through the facilities API
 * can leave the separate {@code facility_ids} list out of date. Skip the rename if any link is uncertain.
 */
public class UpdateCustomer {
    public static void main(String[] args) {
        String customerId = System.getenv("CUSTOMER_ID");
        String name = System.getenv("CUSTOMER_NAME");
        if (customerId == null || customerId.trim().isEmpty() || name == null || name.trim().isEmpty()) {
            System.err.println("Set CUSTOMER_ID to a test customer and CUSTOMER_NAME to its new name.");
            return;
        }
        try (CustomerManager manager = new CustomerManager(System.getenv("R4M_API_KEY"))) {
            System.out.println(rename(manager, customerId.trim(), name.trim()));
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }

    static String rename(CustomerManager manager, String customerId, String name) throws APIException {
        CustomerResource current = manager.getCustomerById(customerId);
        if (current == null || current.getFacilities() == null) {
            return "Customer unchanged because the lookup did not return facilities.";
        }
        List<String> ids = new ArrayList<>(current.getFacilities().size());
        for (CustomerFacility facility : current.getFacilities()) {
            String id = facility == null ? null : facility.getFacilityId();
            if (id == null || id.trim().isEmpty()) {
                return "Customer unchanged because a facility ID is missing.";
            }
            ids.add(id);
        }
        CustomerStoreRequest request = new CustomerStoreRequest();
        request.setName(name);
        request.setFacilityIds(ids);
        CustomerResource result = manager.updateCustomer(customerId, request);
        return result == null ? "No customer details were returned." : "Updated customer: " + result.getName();
    }
}
