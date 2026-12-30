package com.route4me.sdk.examples.addressbook;

import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.addressbook.AddressBookContactV5;
import com.route4me.sdk.services.addressbook.AddressBookContactsBodyRequest;
import com.route4me.sdk.services.addressbook.AddressBookContactsResponse;
import com.route4me.sdk.services.addressbook.AddressBookManagerV5;
import java.io.IOException;
import java.util.Arrays;

/**
 * Searches the address book with a JSON body and selected response fields through
 * {@link AddressBookManagerV5#getContacts(AddressBookContactsBodyRequest)}. Set {@code R4M_API_KEY} and
 * {@code CONTACT_QUERY} to the text to search for; this example reads up to 20 matching contacts.
 */
public class GetContactsByBodyV5 {
    public static void main(String[] args) {
        String query = System.getenv("CONTACT_QUERY");
        if (query == null || query.trim().isEmpty()) {
            System.err.println("Set CONTACT_QUERY to the text to search for in the address book.");
            return;
        }
        AddressBookContactsBodyRequest request = new AddressBookContactsBodyRequest();
        request.setQuery(query.trim());
        request.setFields(Arrays.asList("address_id", "address_alias", "address_1"));
        request.setLimit(20);
        request.setOffset(0);
        try (AddressBookManagerV5 manager = new AddressBookManagerV5(System.getenv("R4M_API_KEY"))) {
            AddressBookContactsResponse response = manager.getContacts(request);
            if (response != null && response.getResults() != null) {
                for (AddressBookContactV5 contact : response.getResults()) {
                    System.out.println("Contact " + contact.getAddressId() + ": " + contact.getAddress1());
                }
            }
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }
}
