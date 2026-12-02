package com.route4me.sdk.services.addressbook;

import com.route4me.sdk.RequestMethod;
import com.route4me.sdk.exception.APIException;
import java.util.Arrays;
import java.util.List;
import org.apache.http.client.utils.URIBuilder;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class AddressBookManagerTest {
    private static class RecordingManager extends AddressBookManager {
        private final String responseJson;
        private URIBuilder uri;
        private Object requestBody;

        RecordingManager(String responseJson) {
            super("test");
            this.responseJson = responseJson;
        }

        @Override
        protected <T> T makeRequest(RequestMethod method, URIBuilder builder, String body, Class<T> type) {
            assertEquals(RequestMethod.GET, method);
            uri = builder;
            return gson.fromJson(responseJson, type);
        }

        @Override
        protected <T> T makeJSONRequest(RequestMethod method, URIBuilder builder, Object body, Class<T> type) {
            assertEquals(RequestMethod.GET, method);
            uri = builder;
            requestBody = body;
            return gson.fromJson(responseJson, type);
        }
    }

    @Test
    public void singleLookupUsesPlainNumericIdAndReturnsFirstContact() throws APIException {
        RecordingManager manager = new RecordingManager("{\"results\":[{\"address_id\":123},{\"address_id\":456}]}");
        assertEquals(123, manager.getContact(123).getAddressId().intValue());
        assertEquals("/api.v4/address_book.php", manager.uri.getPath());
        assertEquals(1, manager.uri.getQueryParams().size());
        assertEquals("address_id", manager.uri.getQueryParams().get(0).getName());
        assertEquals("123", manager.uri.getQueryParams().get(0).getValue());
    }

    @Test
    public void singleLookupReturnsNullForMissingAndEmptyResults() throws APIException {
        for (String response : Arrays.asList("null", "{}", "{\"results\":null}", "{\"results\":[]}")) {
            assertNull(response, new RecordingManager(response).getContact(123));
        }
    }

    @Test
    public void nullListRequestReportsAnArgumentErrorWithoutSendingARequest() throws APIException {
        RecordingManager manager = new RecordingManager("{}");
        try {
            manager.getContacts(null);
            fail("Expected a missing request to be rejected");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("request"));
        }
        assertNull(manager.uri);
    }

    @Test
    public void filteredListStillForwardsIdsAndPagination() throws APIException {
        RecordingManager manager = new RecordingManager("{\"results\":[{\"address_id\":456}]}");
        ContactsRequest request = new ContactsRequest().setAddressIds(Arrays.asList("123", "456")).setLimit(10);
        List<Contact> contacts = manager.getContacts(request);
        assertEquals("123,456", manager.uri.getQueryParams().get(0).getValue());
        assertSame(request, manager.requestBody);
        assertEquals(456, contacts.get(0).getAddressId().intValue());
    }
}
