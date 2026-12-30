package com.route4me.sdk.examples.customers;

import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.examples.utils.ExampleInput;
import com.route4me.sdk.services.customers.CustomerContact;
import com.route4me.sdk.services.customers.CustomerManager;
import com.route4me.sdk.services.customers.CustomerResource;
import com.route4me.sdk.services.customers.CustomerStoreRequest;
import java.io.IOException;
import java.util.Collections;

/** Creates a customer with {@link CustomerManager#createCustomer}; set {@code ACCOUNTABLE_PERSON_ID}. */
public class CreateCustomer {
    public static void main(String[] args) {
        Long accountablePersonId = ExampleInput.toLong("ACCOUNTABLE_PERSON_ID",
                System.getenv("ACCOUNTABLE_PERSON_ID"));
        if (accountablePersonId == null) {
            return;
        }
        try (CustomerManager manager = new CustomerManager(System.getenv("R4M_API_KEY"))) {
            System.out.println(create(manager, accountablePersonId));
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }

    static String create(CustomerManager manager, long accountablePersonId) throws APIException {
        CustomerStoreRequest request = new CustomerStoreRequest();
        request.setName("Test Customer");
        request.setAccountablePersonId(accountablePersonId);
        request.setStatus(1);
        CustomerContact contact = new CustomerContact();
        contact.setType("primary");
        contact.setFirstName("John");
        contact.setLastName("Doe");
        contact.setEmail("john@example.com");
        request.setContacts(Collections.singletonList(contact));
        CustomerResource result = manager.createCustomer(request);
        return result == null ? "No customer details were returned." : "Created customer: " + result.getName();
    }
}
