package com.route4me.sdk.examples.locations;

import com.route4me.sdk.testsupport.MockHttp;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import org.junit.Rule;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

public class LocationQueryTest {
    private static final String NEWLINE = System.lineSeparator();

    @Rule
    public final MockHttp http = new MockHttp();

    @Test
    public void missingAndBlankKeysStopBeforeTheQuery() throws Exception {
        for (String key : new String[] {null, "", "  "}) {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            try (PrintStream err = new PrintStream(bytes, true, StandardCharsets.UTF_8.name())) {
                LocationQuery.run(key, System.out, err, (manager, out) -> fail("Query must not run"));
            }
            assertEquals("Set R4M_API_KEY to your Route4Me API key." + NEWLINE,
                    bytes.toString(StandardCharsets.UTF_8.name()));
        }
        http.assertNoRequests();
    }

    @Test
    public void combinedShowsPageAndColumnCounts() throws Exception {
        http.respond(200, MockHttp.json("{'data':{'items':[{'address_1':'100 Example St'}]},"
                + "'config':{'columns':[{'id':'address_1'},{'id':'address_alias'}]}}"));
        assertEquals("Locations on this page: 1" + NEWLINE + "Configured columns: 2" + NEWLINE,
                output((manager, out) -> GetLocationsCombined.printLocations(manager, "Bakery", out)));
        http.request().assertApiKeyAsBearer().assertJson("page", 1).assertJson("per_page", 10)
                .assertJson("filters.search_query", "Bakery");
        assertEquals(1, http.closeCount());
    }

    @Test
    public void combinedOmitsBlankSearchAndHandlesNoContent() throws Exception {
        http.respondWithoutBody(204);
        assertEquals("No location data returned." + NEWLINE,
                output((manager, out) -> GetLocationsCombined.printLocations(manager, " ", out)));
        http.request().assertJsonLacks("filters");
    }

    @Test
    public void territoriesShowLocationCountsAndUseTerritoryPaging() throws Exception {
        http.respond(200, MockHttp.json("{'items':[{'territory_name':'Downtown','locations_count':0}]}"));
        assertEquals("Downtown: 0" + NEWLINE,
                output((manager, out) -> GetLocationsTerritories.printTerritories(manager, "Down", out)));
        http.request().assertApiKeyAsBearer().assertJson("territories_page", 1)
                .assertJson("territories_per_page", 10).assertJson("territories_search_query", "Down");
    }

    @Test
    public void territoriesOmitAbsentSearchAndHandleNoContent() throws Exception {
        http.respondWithoutBody(204);
        assertEquals("No territories returned." + NEWLINE,
                output((manager, out) -> GetLocationsTerritories.printTerritories(manager, null, out)));
        http.request().assertJsonLacks("territories_search_query");
    }

    @Test
    public void emptyColumnListDisplaysAnExplanation() throws Exception {
        http.respond(200, "[]");
        assertEquals("No export columns returned." + NEWLINE, output(GetLocationsExportColumns::printColumns));
    }

    @Test
    public void exportShowsColumnNameTitleAndAccess() throws Exception {
        http.respond(200, MockHttp.json("[{'field_name':'address_1','field_title':'Address','allowed':false}]"));
        assertEquals("address_1 (Address), allowed: false" + NEWLINE,
                output(GetLocationsExportColumns::printColumns));
        http.request().assertApiKeyAsBearer();
    }

    @Test
    public void failedQueryReportsStatusAndClosesManager() throws Exception {
        http.respond(403, MockHttp.json("{'error':'forbidden'}"));
        assertEquals("Location query failed with HTTP 403." + NEWLINE,
                output(GetLocationsExportColumns::printColumns));
        assertEquals(1, http.closeCount());
    }

    private String output(LocationQuery query) throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8.name())) {
            LocationQuery.run(MockHttp.API_KEY, out, out,
                    (manager, stream) -> query.execute(http.install(manager), stream));
        }
        return bytes.toString(StandardCharsets.UTF_8.name());
    }
}
