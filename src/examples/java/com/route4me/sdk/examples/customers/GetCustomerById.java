package com.route4me.sdk.examples.customers;

import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.customers.CustomerManager;
import java.io.IOException;

/** Gets one customer with {@link CustomerManager#getCustomerById}; set {@code CUSTOMER_ID}. */
public class GetCustomerById {
    public static void main(String[] args) {
        String customerId = args.length > 0 ? args[0] : System.getenv("CUSTOMER_ID");
        if (customerId == null || customerId.trim().isEmpty()) {
            System.err.println("Pass a customer ID or set CUSTOMER_ID.");
            return;
        }
        try (CustomerManager manager = new CustomerManager(System.getenv("R4M_API_KEY"))) {
            System.out.println(manager.getCustomerById(customerId.trim()));
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }
}
