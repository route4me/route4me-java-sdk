package com.route4me.sdk.examples.addressbook;

import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.addressbook.AddressBookManagerV5;
import com.route4me.sdk.services.addressbook.CustomField;
import com.route4me.sdk.services.addressbook.CustomFieldsResponse;
import java.io.IOException;

/**
 * Lists address book fields that group rules can filter on with {@link AddressBookManagerV5#getCustomFields}.
 * Set {@code R4M_API_KEY} to the account's key.
 */
public class GetCustomFieldsV5 {
    public static void main(String[] args) {
        try (AddressBookManagerV5 manager = new AddressBookManagerV5(System.getenv("R4M_API_KEY"))) {
            CustomFieldsResponse response = manager.getCustomFields();
            if (response.getCustomFields() != null) {
                for (CustomField field : response.getCustomFields()) {
                    System.out.println(field);
                }
            }
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }
}
