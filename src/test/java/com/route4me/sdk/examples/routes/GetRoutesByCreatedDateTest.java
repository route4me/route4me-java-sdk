package com.route4me.sdk.examples.routes;

import com.route4me.sdk.services.routing.RoutingManagerV5;
import com.route4me.sdk.services.routing.search.RouteSearchResult;
import com.route4me.sdk.testsupport.MockHttp;
import java.time.LocalDate;
import org.junit.Rule;
import org.junit.Test;

import static com.route4me.sdk.testsupport.MockHttp.json;
import static org.junit.Assert.assertEquals;

/** Offline coverage for the creation-date filter in {@link GetRoutesByCreatedDate}. */
public class GetRoutesByCreatedDateTest {
    @Rule
    public final MockHttp http = new MockHttp();

    @Test
    public void getsTheFirstPageWithACreationDateRange() throws Exception {
        RoutingManagerV5 manager = http.install(new RoutingManagerV5(MockHttp.API_KEY));
        http.respond(200, json("{'data':[{'route_id':'ROUTE-A','route_name':'Morning'}],"
                + "'links':{'next':'page-2'},'meta':{'current_page':1,'total':21}}"));

        RouteSearchResult page = GetRoutesByCreatedDate.firstPage(manager,
                LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31), "America/New_York");

        http.request().assertEndpoint("POST", "wh.route4me.com", "/modules/api/v5.0/routes")
                .assertApiKeyAsBearer().assertContentType("application/json")
                .assertJson("filters.created_date[0]", "2026-10-01")
                .assertJson("filters.created_date[1]", "2026-10-31")
                .assertJsonLacks("filters.schedule_date")
                .assertJson("timezone", "America/New_York")
                .assertJson("page", 1).assertJson("per_page", 20);
        assertEquals("ROUTE-A", page.getData().get(0).getRouteID());
        assertEquals("Morning", page.getData().get(0).getRouteName());
        assertEquals("page-2", page.getLinks().getNext());
        assertEquals(Integer.valueOf(21), page.getMeta().getTotal());
    }
}
