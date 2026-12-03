package com.route4me.sdk.examples.customers;

import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.customers.CustomerManager;
import com.route4me.sdk.services.customers.CustomerStoreRequest;
import java.io.IOException;

/**
 * Renames a customer with {@link CustomerManager#updateCustomer}. Set {@code CUSTOMER_ID} to a test customer and
 * {@code CUSTOMER_NAME} to its new name. Other fields are left unchanged.
 */
public class UpdateCustomer {
    public static void main(String[] args) {
        String customerId = System.getenv("CUSTOMER_ID");
        String name = System.getenv("CUSTOMER_NAME");
        if (customerId == null || customerId.trim().isEmpty() || name == null || name.trim().isEmpty()) {
            System.err.println("Set CUSTOMER_ID to a test customer and CUSTOMER_NAME to its new name.");
            return;
        }
        CustomerStoreRequest request = new CustomerStoreRequest();
        request.setName(name.trim());
        try (CustomerManager manager = new CustomerManager(System.getenv("R4M_API_KEY"))) {
            System.out.println(manager.updateCustomer(customerId.trim(), request));
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }
}
