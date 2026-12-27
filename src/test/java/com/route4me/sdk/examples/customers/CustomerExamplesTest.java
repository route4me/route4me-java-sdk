package com.route4me.sdk.examples.customers;

import com.route4me.sdk.services.customers.CustomerManager;
import com.route4me.sdk.testsupport.MockHttp;
import java.util.Collections;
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
    public void renameSendsAndPrintsOnlyTheCustomerName() throws Exception {
        http.respond(200, CUSTOMER);
        try (CustomerManager manager = http.install(new CustomerManager(MockHttp.API_KEY))) {
            assertEquals("Updated customer: Example Bakery",
                    UpdateCustomer.rename(manager, "CUST-1", "Example Bakery"));
        }
        http.request().assertEndpoint("PUT", HOST, CUSTOMERS + "/CUST-1").assertApiKeyAsBearer()
                .assertJson("name", "Example Bakery");
        assertEquals(Collections.singleton("name"), http.request().jsonKeys());
    }
}
