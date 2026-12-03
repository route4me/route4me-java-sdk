package com.route4me.sdk.services.telematics;

import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.testsupport.MockHttp;
import org.junit.Rule;
import org.junit.Test;

import static com.route4me.sdk.testsupport.MockHttp.json;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** Mocked contracts from the published API5/telematics-vendors.json directory schema. */
public class TelematicsDirectoryV5Test {

    private static final String WH = "wh.route4me.com";
    private static final String DIRECTORY = "/modules/api/v5.0/telematics";

    @Rule
    public final MockHttp http = new MockHttp();

    private TelematicsManager manager() {
        return http.install(new TelematicsManager(MockHttp.API_KEY));
    }

    @Test
    public void listReadsTheVendorsWrapperFromTheDirectory() throws Exception {
        TelematicsManager manager = manager();
        http.respond(200, json("{'vendors':[{'id':55,'name':'Example Fleet','slug':'example-fleet',"
                + "'description':'Fleet tracking','logo_url':'https://example.com/logo.png',"
                + "'website_url':'https://example.com','api_docs_url':'https://example.com/docs',"
                + "'is_integrated':false,'size':'regional'}]}"));

        TelematicsDirectoryV5Response result = manager.getTelematicsDirectoryV5();

        http.request().assertEndpoint("GET", WH, DIRECTORY).assertApiKeyAsBearer().assertNoBody();
        assertTrue(http.request().getQueryParameters().isEmpty());
        assertEquals(1, result.getVendors().size());
        TelematicsDirectoryVendorV5 vendor = result.getVendors().get(0);
        assertEquals(Long.valueOf(55), vendor.getId());
        assertEquals("Example Fleet", vendor.getName());
        assertEquals("example-fleet", vendor.getSlug());
        assertEquals("Fleet tracking", vendor.getDescription());
        assertEquals("https://example.com/logo.png", vendor.getLogoUrl());
        assertEquals("https://example.com", vendor.getWebsiteUrl());
        assertEquals("https://example.com/docs", vendor.getApiDocsUrl());
        assertEquals(Boolean.FALSE, vendor.getIsIntegrated());
        assertEquals("regional", vendor.getSize());
        assertNull(vendor.getFeatures());
        assertNull(vendor.getCountries());
    }

    @Test
    public void searchSendsOnlyThePublishedFieldsAndReadsVendors() throws Exception {
        TelematicsManager manager = manager();
        http.respond(200, json("{'vendors':[{'id':77,'name':'Integrated Fleet','is_integrated':true}]}"));
        TelematicsDirectoryQueryV5 query = new TelematicsDirectoryQueryV5().setSize("global")
                .setIsIntegrated(true).setFeature("engine hours").setCountry("US")
                .setSearch("fleet & dispatch").setPage(2).setPerPage(20);

        TelematicsDirectoryV5Response result = manager.searchTelematicsDirectoryV5(query);

        http.request().assertEndpoint("GET", WH, DIRECTORY + "/search").assertApiKeyAsBearer().assertNoBody()
                .assertQuery("size", "global").assertQuery("is_integrated", "1")
                .assertQuery("feature", "engine hours").assertQuery("country", "US")
                .assertQuery("search", "fleet & dispatch").assertQuery("page", "2").assertQuery("per_page", "20");
        assertEquals(7, http.request().getQueryParameters().size());
        assertEquals(Long.valueOf(77), result.getVendors().get(0).getId());
        assertEquals(Boolean.TRUE, result.getVendors().get(0).getIsIntegrated());
    }

    @Test
    public void searchOmitsNullFiltersAndPreservesFalse() throws Exception {
        TelematicsManager manager = manager();
        http.respondToAll(200, json("{'vendors':[]}"));

        assertTrue(manager.searchTelematicsDirectoryV5(null).getVendors().isEmpty());
        manager.searchTelematicsDirectoryV5(new TelematicsDirectoryQueryV5());
        manager.searchTelematicsDirectoryV5(new TelematicsDirectoryQueryV5().setIsIntegrated(false));

        assertTrue(http.request(0).getQueryParameters().isEmpty());
        assertTrue(http.request(1).getQueryParameters().isEmpty());
        http.request(2).assertQuery("is_integrated", "0");
        assertEquals(1, http.request(2).getQueryParameters().size());
    }

    @Test
    public void comparisonSendsTheSelectionAndReadsFeaturesAndCountries() throws Exception {
        TelematicsManager manager = manager();
        http.respond(200, json("{'vendors':[{'id':55,'name':'Example Fleet',"
                + "'features':[{'id':1,'name':'Engine Hours','slug':'engine-hours','feature_group':'Analytics'}],"
                + "'countries':[{'id':230,'country_code':'US','country_name':'United States'}]},"
                + "{'id':77,'name':'Other Fleet','features':[],'countries':[]}]}"));

        TelematicsDirectoryV5Response result = manager.compareTelematicsVendorsV5("55,77");

        http.request().assertEndpoint("GET", WH, DIRECTORY + "/vendors").assertApiKeyAsBearer().assertNoBody()
                .assertQuery("vendors", "55,77").assertQuery("vendor_id", null);
        assertEquals(1, http.request().getQueryParameters().size());
        assertEquals(2, result.getVendors().size());
        TelematicsDirectoryVendorV5 vendor = result.getVendors().get(0);
        assertEquals(Long.valueOf(55), vendor.getId());
        TelematicsDirectoryVendorV5.Feature feature = vendor.getFeatures().get(0);
        assertEquals(Long.valueOf(1), feature.getId());
        assertEquals("Engine Hours", feature.getName());
        assertEquals("engine-hours", feature.getSlug());
        assertEquals("Analytics", feature.getFeatureGroup());
        TelematicsDirectoryVendorV5.Country country = vendor.getCountries().get(0);
        assertEquals(Long.valueOf(230), country.getId());
        assertEquals("US", country.getCountryCode());
        assertEquals("United States", country.getCountryName());
        assertTrue(result.getVendors().get(1).getFeatures().isEmpty());
        assertTrue(result.getVendors().get(1).getCountries().isEmpty());
    }

    @Test
    public void comparisonOmitsANullSelectionAndPreservesSelectionText() throws Exception {
        TelematicsManager manager = manager();
        http.respondToAll(200, json("{'vendors':[]}"));

        assertTrue(manager.compareTelematicsVendorsV5(null).getVendors().isEmpty());
        manager.compareTelematicsVendorsV5("55, 77&88");

        assertTrue(http.request(0).getQueryParameters().isEmpty());
        http.request(1).assertQuery("vendors", "55, 77&88");
        assertEquals(1, http.request(1).getQueryParameters().size());
    }

    @Test
    public void directoryErrorsBecomeApiExceptions() {
        final TelematicsManager manager = manager();
        http.respondToAll(503, json("{'message':'Unavailable'}"));

        APIException listed = http.expectApiException(() -> manager.getTelematicsDirectoryV5());
        APIException searched = http.expectApiException(() -> manager.searchTelematicsDirectoryV5(null));
        APIException compared = http.expectApiException(() -> manager.compareTelematicsVendorsV5("55,77"));

        assertEquals(503, listed.getStatusCode());
        assertEquals(503, searched.getStatusCode());
        assertEquals(503, compared.getStatusCode());
    }
}
