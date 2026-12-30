package com.route4me.sdk.examples.addressbook;

import com.route4me.sdk.examples.utils.ExampleInput;
import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.addressbook.AddressBookContactV5;
import com.route4me.sdk.services.addressbook.AddressBookContactsResponse;
import com.route4me.sdk.services.addressbook.AddressBookManagerV5;
import java.io.IOException;
import java.util.List;

/**
 * Reads selected contacts with {@link AddressBookManagerV5#getContactsByIds}. Set {@code R4M_API_KEY} and
 * {@code CONTACT_IDS} to a comma-separated list of contact IDs in that account.
 */
public class GetContactsByIdsV5 {
    public static void main(String[] args) {
        List<Long> ids = ExampleInput.toLongs("CONTACT_IDS", System.getenv("CONTACT_IDS"));
        if (ids == null) {
            return;
        }
        if (ids.isEmpty()) {
            System.err.println("Set CONTACT_IDS to a comma-separated list of contact IDs to read.");
            return;
        }
        long[] contactIds = new long[ids.size()];
        for (int i = 0; i < ids.size(); i++) {
            contactIds[i] = ids.get(i);
        }
        try (AddressBookManagerV5 manager = new AddressBookManagerV5(System.getenv("R4M_API_KEY"))) {
            AddressBookContactsResponse response = manager.getContactsByIds(contactIds);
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
