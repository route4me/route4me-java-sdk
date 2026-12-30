package com.route4me.sdk.examples.customers;

import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.customers.CustomerManager;
import com.route4me.sdk.services.customers.CustomerResource;
import com.route4me.sdk.services.customers.CustomerStoreRequest;
import java.io.IOException;

/**
 * Renames a customer with {@link CustomerManager#updateCustomer}. Set {@code CUSTOMER_ID} to a test customer and
 * {@code CUSTOMER_NAME} to its new name. Omitting {@code facility_ids} from the update removes every facility
 * link. Read the current IDs first and skip the rename if the lookup did not return them.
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
        if (current == null || current.getFacilityIds() == null) {
            return "Customer unchanged because the lookup did not return facility IDs.";
        }
        CustomerStoreRequest request = new CustomerStoreRequest();
        request.setName(name);
        request.setFacilityIds(current.getFacilityIds());
        CustomerResource result = manager.updateCustomer(customerId, request);
        return result == null ? "No customer details were returned." : "Updated customer: " + result.getName();
    }
}
