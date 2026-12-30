package com.route4me.sdk.examples.customers;

import com.route4me.sdk.services.customers.CustomerManager;
import com.route4me.sdk.testsupport.MockHttp;
import org.junit.Rule;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class CustomerExamplesTest {
    private static final String HOST = "wh.route4me.com";
    private static final String CUSTOMERS = "/modules/api/v5.0/customers";
    private static final String CUSTOMER = MockHttp.json("{'name':'Example Bakery','customer_id':'CUST-1',"
            + "'contacts':[{'email':'contact@example.com'}],'tax_id':'test-tax-id'}");

    @Rule
    public final MockHttp http = new MockHttp();

    @Test
    public void createSendsTheAccountablePersonAndHandlesAnEmptyResponse() throws Exception {
        http.respondWithoutBody(204);
        try (CustomerManager manager = http.install(new CustomerManager(MockHttp.API_KEY))) {
            assertEquals("No customer details were returned.", CreateCustomer.create(manager, 3000000001L));
        }
        http.request().assertEndpoint("POST", HOST, CUSTOMERS).assertApiKeyAsBearer()
                .assertJson("name", "Test Customer").assertJson("accountable_person_id", 3000000001L)
                .assertJson("contacts[0].type", "primary");
    }

    @Test
    public void lookupPrintsOnlyTheCustomerName() throws Exception {
        http.respond(200, CUSTOMER);
        try (CustomerManager manager = http.install(new CustomerManager(MockHttp.API_KEY))) {
            assertEquals("Customer: Example Bakery", GetCustomerById.lookup(manager, "CUST-1"));
        }
        http.request().assertEndpoint("GET", HOST, CUSTOMERS + "/CUST-1").assertApiKeyAsBearer().assertNoBody();
    }

    @Test
    public void renamePreservesFacilityLinksAndPrintsOnlyTheName() throws Exception {
        http.respond(200, MockHttp.json("{'name':'Old name','customer_id':'CUST-1','facility_ids':['FAC-1'],"
                + "'facilities':[{'facility_id':'FAC-1'},{'facility_id':'FAC-2'}],"
                + "'contacts':[{'email':'contact@example.com'}],'tax_id':'test-tax-id'}"));
        http.respond(200, CUSTOMER);
        try (CustomerManager manager = http.install(new CustomerManager(MockHttp.API_KEY))) {
            assertEquals("Updated customer: Example Bakery",
                    UpdateCustomer.rename(manager, "CUST-1", "Example Bakery"));
        }
        assertEquals(2, http.requestCount());
        http.request(0).assertEndpoint("GET", HOST, CUSTOMERS + "/CUST-1").assertApiKeyAsBearer().assertNoBody();
        http.request(1).assertEndpoint("PUT", HOST, CUSTOMERS + "/CUST-1").assertApiKeyAsBearer()
                .assertJson("name", "Example Bakery").assertJson("facility_ids[0]", "FAC-1")
                .assertJson("facility_ids[1]", "FAC-2");
        assertEquals(2, http.request(1).json().getAsJsonArray("facility_ids").size());
        assertEquals(2, http.request(1).jsonKeys().size());
    }

    @Test
    public void renameSendsAnExplicitEmptyListWhenTheCustomerHasNoFacilities() throws Exception {
        http.respond(200, MockHttp.json("{'customer_id':'CUST-1','facility_ids':['STALE'],'facilities':[]}"));
        http.respondWithoutBody(204);
        try (CustomerManager manager = http.install(new CustomerManager(MockHttp.API_KEY))) {
            assertEquals("No customer details were returned.", UpdateCustomer.rename(manager, "CUST-1", "Bakery"));
        }
        assertEquals(0, http.request(1).json().getAsJsonArray("facility_ids").size());
    }

    @Test
    public void renameStopsWhenOnlyTheStaleListIsAvailable() throws Exception {
        http.respond(200, MockHttp.json("{'customer_id':'CUST-1','facility_ids':['STALE']}"));
        try (CustomerManager manager = http.install(new CustomerManager(MockHttp.API_KEY))) {
            assertEquals("Customer unchanged because the lookup did not return facilities.",
                    UpdateCustomer.rename(manager, "CUST-1", "Bakery"));
        }
        http.request().assertEndpoint("GET", HOST, CUSTOMERS + "/CUST-1");
    }

    @Test
    public void renameDoesNotSendAPartialListOfFacilities() throws Exception {
        http.respond(200, MockHttp.json("{'facilities':[{'facility_id':'FAC-1'},{}]}"));
        http.respond(200, MockHttp.json("{'facilities':[null]}"));
        http.respond(200, MockHttp.json("{'facilities':[{'facility_id':'  '}]}"));
        try (CustomerManager manager = http.install(new CustomerManager(MockHttp.API_KEY))) {
            for (int i = 0; i < 3; i++) {
                assertEquals("Customer unchanged because a facility ID is missing.",
                        UpdateCustomer.rename(manager, "CUST-1", "Bakery"));
                http.request(i).assertEndpoint("GET", HOST, CUSTOMERS + "/CUST-1");
            }
        }
        assertEquals(3, http.requestCount());
    }

    @Test
    public void renameDoesNotWriteAfterALookupError() throws Exception {
        http.respond(404, MockHttp.json("{'message':'Customer not found'}"));
        try (CustomerManager manager = http.install(new CustomerManager(MockHttp.API_KEY))) {
            http.expectApiException(() -> UpdateCustomer.rename(manager, "CUST-1", "Bakery"));
        }
        http.request().assertEndpoint("GET", HOST, CUSTOMERS + "/CUST-1");
    }
}
