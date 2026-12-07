package com.route4me.sdk.services.addressbook;

import com.route4me.sdk.AsyncJob;
import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.responses.StatusResponse;
import com.route4me.sdk.testsupport.MockHttp;
import org.junit.Rule;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.route4me.sdk.testsupport.MockHttp.json;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Unit tests for {@link AddressBookManagerV5}: address-book contacts, batch and area operations,
 * clustering, exports, job tracking and groups on the V5 API.
 */
public class AddressBookManagerV5Test {

    private static final String HOST = "wh.route4me.com";
    private static final String BOOK_EP = "/modules/api/v5.0/address-book";
    private static final String ADDRESSES_EP = BOOK_EP + "/addresses";
    private static final String CONTACT = json("{'address_id':12345,'member_id':1001,'address_1':'100 Example St',"
            + "'address_alias':'Example Bakery','first_name':'Alex','cached_lat':40.1,'cached_lng':-74.1,"
            + "'service_time':300,'address_stop_type':'DELIVERY','tags':['vip'],'in_route_count':2}");
    private static final String CONTACTS = "{\"results\":[" + CONTACT + "],\"total\":1}";
    private static final String STATUS_TRUE = json("{'status':true}");
    private static final String JOB_ID = "C0FFEE0000000000000000000000000E";
    private static final String JOB_STATUS_URL = "https://" + HOST + BOOK_EP + "/job-tracker/status/" + JOB_ID;

    @Rule
    public final MockHttp http = new MockHttp();

    /** Returns a manager that sends its requests to the mocked client. */
    private AddressBookManagerV5 manager() {
        return http.install(new AddressBookManagerV5(MockHttp.API_KEY));
    }

    /** Queues a {@code 202 Accepted} reply without a body, with the job ID and the job status URL. */
    private void respondWithQueuedJob() {
        http.respondWithHeaders(202, null, "x-job-id", JOB_ID, "Location", JOB_STATUS_URL);
    }

    /** Asserts that a job came back from {@link #respondWithQueuedJob()}. */
    private static void assertQueuedJob(AsyncJob job) {
        assertEquals(202, job.getStatusCode());
        assertEquals(JOB_ID, job.getJobId());
        assertEquals(JOB_STATUS_URL, job.getLocation());
        assertEquals("", job.getBody());
    }

    /** Builds a sample address book contact with fake data. */
    private static AddressBookContactV5 contact() {
        AddressBookContactV5 contact = new AddressBookContactV5();
        contact.setAddress1("100 Example St");
        contact.setAddressAlias("Example Bakery");
        contact.setFirstName("Alex");
        contact.setCachedLat(40.1);
        contact.setCachedLng(-74.1);
        return contact;
    }

    /** Builds sample filters with fake data. */
    private static AddressBookContactsFilter filter() {
        Map<String, Object> circle = new LinkedHashMap<>();
        circle.put("center", Arrays.asList(40.1, -74.1));
        circle.put("distance", 500);
        SelectedArea area = new SelectedArea();
        area.setType("circle");
        area.setValue(circle);
        AddressBookContactsFilter filter = new AddressBookContactsFilter();
        filter.setQuery("Bakery");
        filter.setSelectedAreas(Collections.singletonList(area));
        filter.setBoundingBox(box());
        filter.setDisplayList(Collections.singletonList("routed"));
        filter.setIsAssigned(true);
        return filter;
    }

    /** Builds a sample bounding box. */
    private static BoundingBox box() {
        BoundingBox box = new BoundingBox();
        box.setTop(41.0);
        box.setLeft(-75.0);
        box.setBottom(40.0);
        box.setRight(-74.0);
        return box;
    }

    @Test
    public void getContactsSendsTheQueryInBrackets() throws Exception {
        AddressBookManagerV5 manager = manager();
        http.respondToAll(200, CONTACTS);
        AddressBookContactsQuery query = new AddressBookContactsQuery();
        query.setFields(Arrays.asList("address_id", "address_1"));
        query.setDisplay("routed");
        query.setDisplayList(Collections.singletonList("unrouted"));
        query.setQuery("Bakery");
        query.setLimit(50);
        query.setOffset(100);

        AddressBookContactsResponse all = manager.getContacts(query);
        manager.getContacts((AddressBookContactsQuery) null);

        http.request(0).assertEndpoint("GET", HOST, ADDRESSES_EP + "/index/all").assertApiKeyAsBearer().assertNoBody()
                .assertQueryValues("fields[]", "address_id", "address_1")
                .assertQuery("display", "routed")
                .assertQueryValues("display_list[]", "unrouted")
                .assertQuery("query", "Bakery")
                .assertQuery("limit", "50")
                .assertQuery("offset", "100")
                .assertNoQuery("fields");
        assertTrue(http.request(1).getQueryParameters().isEmpty());
        assertEquals(Integer.valueOf(1), all.getTotal());
        assertEquals("DELIVERY", all.getResults().get(0).getAddressStopType());
        assertEquals(Long.valueOf(300), all.getResults().get(0).getServiceTime());
    }

    /** Regression: the body sent {@code filters}; the spec reads {@code query}, {@code filter} and a range. */
    @Test
    public void getContactsPostsTheSpecBody() throws Exception {
        AddressBookManagerV5 manager = manager();
        http.respond(200, CONTACTS);
        AddressBookContactsBodyRequest request = new AddressBookContactsBodyRequest();
        request.setQuery("Main");
        request.setFields(Arrays.asList("address_id", "address_1"));
        request.setFilter(filter());
        request.setOrderBy(Collections.singletonList(Arrays.asList("address_alias", "asc")));
        request.setLimit(10);
        request.setOffset(20);

        AddressBookContactsResponse all = manager.getContacts(request);

        http.request().assertEndpoint("POST", HOST, ADDRESSES_EP + "/index/all").assertApiKeyAsBearer()
                .assertJson("query", "Main")
                .assertJson("fields[1]", "address_1")
                .assertJson("filter.query", "Bakery")
                .assertJson("filter.selected_areas[0].type", "circle")
                .assertJson("filter.selected_areas[0].value.distance", 500)
                .assertJson("filter.bounding_box.top", 41.0)
                .assertJson("filter.display_list[0]", "routed")
                .assertJson("filter.is_assigned", true)
                .assertJson("order_by[0][0]", "address_alias")
                .assertJson("order_by[0][1]", "asc")
                .assertJson("limit", 10)
                .assertJson("offset", 20)
                .assertJsonLacks("filters", "page");
        assertEquals("Example Bakery", all.getResults().get(0).getAddressAlias());
    }

    @Test
    public void getContactsPaginatedSendsThePage() throws Exception {
        AddressBookManagerV5 manager = manager();
        http.respondToAll(200, CONTACTS);
        AddressBookContactsPaginatedQuery query = new AddressBookContactsPaginatedQuery();
        query.setPage(2);
        query.setPerPage(30);
        query.setDisplayList(Arrays.asList("routed", "unrouted"));
        AddressBookContactsBodyPaginatedRequest body = new AddressBookContactsBodyPaginatedRequest();
        body.setFilter(filter());
        body.setPage(3);
        body.setPerPage(20);

        manager.getContactsPaginated(query);
        AddressBookContactsResponse page = manager.getContactsPaginated(body);

        http.request(0).assertEndpoint("GET", HOST, ADDRESSES_EP + "/index/pagination").assertNoBody()
                .assertQuery("page", "2")
                .assertQuery("per_page", "30")
                .assertQueryValues("display_list[]", "routed", "unrouted");
        http.request(1).assertEndpoint("POST", HOST, ADDRESSES_EP + "/index/pagination")
                .assertJson("page", 3)
                .assertJson("per_page", 20)
                .assertJson("filter.query", "Bakery")
                .assertJsonLacks("limit", "offset");
        assertEquals(1, page.getResults().size());
    }

    @Test
    public void paginatedListsExposeThePagingFields() throws Exception {
        AddressBookManagerV5 manager = manager();
        http.respond(200, json("{'results':[],'total':45,'current_page':2,'last_page':3,'per_page':20,"
                + "'fields':['address_id','address_1']}"));
        AddressBookContactsPaginatedQuery query = new AddressBookContactsPaginatedQuery();
        query.setPage(2);

        AddressBookContactsResponse page = manager.getContactsPaginated(query);

        assertEquals(Integer.valueOf(45), page.getTotal());
        assertEquals(Integer.valueOf(2), page.getCurrentPage());
        assertEquals(Integer.valueOf(3), page.getLastPage());
        assertEquals(Integer.valueOf(20), page.getPerPage());
        assertEquals(Arrays.asList("address_id", "address_1"), page.getFields());
    }

    @Test
    public void emptyContactArrayReturnsAnEmptyListWithoutMetadata() throws Exception {
        AddressBookManagerV5 manager = manager();
        http.respond(200, "[]");

        AddressBookContactsResponse page = manager.getContactsPaginated(new AddressBookContactsPaginatedQuery());

        assertEquals(Collections.emptyList(), page.getResults());
        assertNullListMetadata(page);
    }

    @Test
    public void omittedAndExplicitlyNullEnvelopeFieldsStayNull() throws Exception {
        AddressBookManagerV5 manager = manager();
        String nullFields = json("{'results':null,'fields':null,'total':null,'current_page':null,"
                + "'last_page':null,'per_page':null}");

        for (String envelope : Arrays.asList("{}", nullFields)) {
            http.respond(200, envelope);
            AddressBookContactsResponse page = manager.getContactsPaginated(new AddressBookContactsPaginatedQuery());

            assertNull(envelope, page.getResults());
            assertNullListMetadata(page);
        }
    }

    private static void assertNullListMetadata(AddressBookContactsResponse page) {
        assertNull(page.getTotal());
        assertNull(page.getFields());
        assertNull(page.getCurrentPage());
        assertNull(page.getLastPage());
        assertNull(page.getPerPage());
    }

    @Test
    public void jsonNullContactListReturnsNull() throws Exception {
        AddressBookManagerV5 manager = manager();
        http.respond(200, "null");

        assertNull(manager.getContacts(new AddressBookContactsBodyRequest()));
    }

    @Test
    public void clusteringByQueryAndByBody() throws Exception {
        AddressBookManagerV5 manager = manager();
        http.respond(200, json("{'clusters':[{'geohash':'dr5ru','lat':40.1,'lng':-74.1,'bbox':[[40.0,-74.2],"
                + "[40.2,-74.0]],'address_count':7}],'total':7}"))
                .respond(200, json("{'clusters':[{'cluster':{'geohash':'dr5','lat':40.5,'lng':-74.5},"
                        + "'address_count':3}],'total':3}"));
        AddressBookClusteringQuery query = new AddressBookClusteringQuery();
        query.setDisplay("unrouted");
        query.setQuery("Bakery");
        AddressBookClustering clustering = new AddressBookClustering();
        clustering.setPrecision(6);
        AddressBookClusteringRequest body = new AddressBookClusteringRequest();
        body.setQuery("Main");
        body.setClustering(clustering);
        body.setFilter(filter());

        AddressBookClusteringResponse flat = manager.getAddressBookContactsClustering(query);
        AddressBookClusteringResponse nested = manager.getAddressBookContactsClustering(body);

        http.request(0).assertEndpoint("GET", HOST, ADDRESSES_EP + "/index/clustering").assertNoBody()
                .assertQuery("display", "unrouted")
                .assertQuery("query", "Bakery");
        http.request(1).assertEndpoint("POST", HOST, ADDRESSES_EP + "/index/clustering")
                .assertJson("query", "Main")
                .assertJson("clustering.precision", 6)
                .assertJson("filter.bounding_box.right", -74.0);
        assertEquals("dr5ru", flat.getClusters().get(0).getGeohash());
        assertEquals(Integer.valueOf(7), flat.getClusters().get(0).getAddressCount());
        assertEquals(-74.0, flat.getClusters().get(0).getBbox().get(1).get(1), 0.0);
        assertEquals("dr5", nested.getClusters().get(0).getCluster().getGeohash());
        assertEquals(Integer.valueOf(3), nested.getTotal());
    }

    @Test
    public void getContactByIdAndByIds() throws Exception {
        AddressBookManagerV5 manager = manager();
        http.respond(200, CONTACT).respond(200, CONTACTS);

        AddressBookContactV5 contact = manager.getContactById(12345L);
        AddressBookContactsResponse contacts = manager.getContactsByIds(new long[] {12345L, 12346L});

        http.request(0).assertEndpoint("GET", HOST, ADDRESSES_EP + "/show").assertQuery("address_id", "12345")
                .assertNoBody();
        http.request(1).assertEndpoint("POST", HOST, ADDRESSES_EP + "/show")
                .assertJson("address_ids[0]", 12345)
                .assertJson("address_ids[1]", 12346);
        assertEquals(Long.valueOf(12345), contact.getAddressId());
        assertEquals(1, contacts.getResults().size());
    }

    @Test
    public void addAndUpdateContactSendTheContact() throws Exception {
        AddressBookManagerV5 manager = manager();
        http.respondToAll(200, CONTACT);
        AddressBookContactV5 change = contact();
        change.setServiceTime(600L);
        change.setTags(Collections.singletonList("vip"));

        AddressBookContactV5 created = manager.addContact(contact());
        manager.updateContact(12345L, change);

        http.request(0).assertEndpoint("POST", HOST, ADDRESSES_EP)
                .assertJson("address_1", "100 Example St")
                .assertJson("address_alias", "Example Bakery")
                .assertJson("first_name", "Alex")
                .assertJson("cached_lat", 40.1)
                .assertJsonLacks("address_id", "service_time");
        http.request(1).assertEndpoint("PUT", HOST, ADDRESSES_EP + "/12345")
                .assertJson("cached_lng", -74.1)
                .assertJson("service_time", 600)
                .assertJson("tags[0]", "vip");
        assertEquals(Long.valueOf(1001), created.getMemberId());
        assertEquals(Integer.valueOf(2), created.getInRouteCount());
    }

    @Test
    public void contactRequiredFieldsAreCheckedBeforeSending() {
        final AddressBookManagerV5 manager = manager();
        final AddressBookContactV5 noAddress = contact();
        noAddress.setAddress1(null);
        final AddressBookContactV5 noLat = contact();
        noLat.setCachedLat(null);
        final AddressBookContactV5 noLng = contact();
        noLng.setCachedLng(null);
        final BatchCreateContactsRequest batch = new BatchCreateContactsRequest();
        batch.setData(Arrays.asList(contact(), noLng));

        http.expectThrows(IllegalArgumentException.class, () -> manager.addContact(null));
        http.expectThrows(IllegalArgumentException.class, () -> manager.addContact(noAddress));
        http.expectThrows(IllegalArgumentException.class, () -> manager.updateContact(12345L, noLat));
        http.expectThrows(IllegalArgumentException.class, () -> manager.batchCreateContacts(batch));
        http.assertNoRequests();
    }

    /** Regression: batch-update wrapped the contacts in {@code data}; the spec reads {@code address_ids} and fields. */
    @Test
    public void batchUpdateContactsSendsIdsAndFieldsFlat() throws Exception {
        AddressBookManagerV5 manager = manager();
        http.respond(200, "[" + CONTACT + "]").respond(200, CONTACTS);
        BatchUpdateContactsRequest update = new BatchUpdateContactsRequest();
        update.setAddressIds(Arrays.asList(12345L, 12346L));
        update.setAddressGroup("North");
        update.setIsDeleted(false);

        AddressBookContactsResponse fromArray = manager.batchUpdateContacts(update);
        AddressBookContactsResponse fromObject = manager.batchUpdateContacts(update);

        http.request(0).assertEndpoint("PUT", HOST, ADDRESSES_EP + "/batch-update")
                .assertJson("address_ids[0]", 12345)
                .assertJson("address_ids[1]", 12346)
                .assertJson("address_group", "North")
                .assertJson("is_deleted", false)
                .assertJsonLacks("data", "address_1");
        assertEquals("Example Bakery", fromArray.getResults().get(0).getAddressAlias());
        assertNull(fromArray.getTotal());
        assertEquals(Integer.valueOf(1), fromObject.getTotal());
    }

    @Test
    public void batchCreateAndDelete() throws Exception {
        AddressBookManagerV5 manager = manager();
        http.respond(200, STATUS_TRUE).respond(200, STATUS_TRUE);
        respondWithQueuedJob();
        BatchCreateContactsRequest create = new BatchCreateContactsRequest();
        create.setData(Collections.singletonList(contact()));

        StatusResponse created = manager.batchCreateContacts(create);
        AsyncJob deleted = manager.deleteContacts(new long[] {12345L});
        AsyncJob queued = manager.deleteContacts(new long[] {12346L});

        http.request(0).assertEndpoint("POST", HOST, ADDRESSES_EP + "/batch-create")
                .assertJson("data[0].first_name", "Alex");
        http.request(1).assertEndpoint("DELETE", HOST, ADDRESSES_EP + "/delete").assertJson("address_ids[0]", 12345);
        http.request(2).assertEndpoint("DELETE", HOST, ADDRESSES_EP + "/delete").assertJson("address_ids[0]", 12346);
        assertTrue(created.getStatus());
        assertEquals(200, deleted.getStatusCode());
        assertNull(deleted.getJobId());
        assertTrue(deleted.getBodyAs(StatusResponse.class).getStatus());
        assertQueuedJob(queued);
    }

    @Test
    public void areaOperationsSendTheFilterAndAcceptAQueuedJob() throws Exception {
        AddressBookManagerV5 manager = manager();
        respondWithQueuedJob();
        respondWithQueuedJob();
        AddressBookAreasFilter areas = new AddressBookAreasFilter();
        areas.setQuery("Bakery");
        areas.setBoundingBox(box());
        AddressBookContactV5 data = new AddressBookContactV5();
        data.setAddressGroup("North");
        data.setColor("ff0000");
        UpdateContactsByAreasRequest update = new UpdateContactsByAreasRequest();
        update.setFilter(areas);
        update.setData(data);

        AsyncJob updated = manager.updateAddressBookContactByAreas(update);
        AsyncJob removed = manager.removeAddressBookContactsByAreas(areas);

        http.request(0).assertEndpoint("PUT", HOST, ADDRESSES_EP + "/update-by-areas")
                .assertJson("filter.query", "Bakery")
                .assertJson("filter.bounding_box.left", -75.0)
                .assertJson("data.address_group", "North")
                .assertJson("data.color", "ff0000");
        http.request(1).assertEndpoint("DELETE", HOST, ADDRESSES_EP + "/delete-by-areas")
                .assertJson("filter.query", "Bakery")
                .assertJson("filter.bounding_box.bottom", 40.0);
        assertQueuedJob(updated);
        assertQueuedJob(removed);
    }

    /** Regression: a {@code null} body was sent as the JSON text {@code null}. */
    @Test
    public void aNullRequestIsRejectedBeforeSending() {
        final AddressBookManagerV5 manager = manager();
        final BatchCreateContactsRequest noData = new BatchCreateContactsRequest();
        final BatchCreateContactsRequest emptyData = new BatchCreateContactsRequest();
        emptyData.setData(Collections.<AddressBookContactV5>emptyList());
        final BatchUpdateContactsRequest noIds = new BatchUpdateContactsRequest();
        noIds.setAddressGroup("North");
        final BatchUpdateContactsRequest emptyIds = new BatchUpdateContactsRequest();
        emptyIds.setAddressIds(Collections.<Long>emptyList());

        http.expectThrows(IllegalArgumentException.class,
            () -> manager.getContacts((AddressBookContactsBodyRequest) null));
        http.expectThrows(IllegalArgumentException.class,
            () -> manager.getContactsPaginated((AddressBookContactsBodyPaginatedRequest) null));
        http.expectThrows(IllegalArgumentException.class,
            () -> manager.getAddressBookContactsClustering((AddressBookClusteringRequest) null));
        http.expectThrows(IllegalArgumentException.class, () -> manager.batchCreateContacts(null));
        http.expectThrows(IllegalArgumentException.class, () -> manager.batchCreateContacts(noData));
        http.expectThrows(IllegalArgumentException.class, () -> manager.batchCreateContacts(emptyData));
        http.expectThrows(IllegalArgumentException.class, () -> manager.batchUpdateContacts(null));
        http.expectThrows(IllegalArgumentException.class, () -> manager.batchUpdateContacts(noIds));
        http.expectThrows(IllegalArgumentException.class, () -> manager.batchUpdateContacts(emptyIds));
        http.expectThrows(IllegalArgumentException.class, () -> manager.exportAddresses(null));
        http.expectThrows(IllegalArgumentException.class, () -> manager.exportAddressesByAreas(null));
        http.expectThrows(IllegalArgumentException.class, () -> manager.exportAddressesByAreaIds(null));
        http.assertNoRequests();
    }

    /** Regression: no IDs sent {@code {}} or {@code {"address_ids":[]}} to an endpoint that also deletes by filter. */
    @Test
    public void contactIdsAreRequiredBeforeSending() {
        final AddressBookManagerV5 manager = manager();

        http.expectThrows(IllegalArgumentException.class, () -> manager.deleteContacts(null));
        http.expectThrows(IllegalArgumentException.class, () -> manager.deleteContacts(new long[0]));
        http.expectThrows(IllegalArgumentException.class, () -> manager.getContactsByIds(null));
        http.expectThrows(IllegalArgumentException.class, () -> manager.getContactsByIds(new long[0]));
        http.assertNoRequests();
    }

    /** Regression: a missing or empty filter was sent as {@code {}}, which could match every contact. */
    @Test
    public void areaDeletesAndUpdatesNeedAnAreaBeforeSending() {
        final AddressBookManagerV5 manager = manager();
        final AddressBookAreasFilter textOnly = new AddressBookAreasFilter();
        textOnly.setQuery("Bakery");
        final AddressBookAreasFilter noAreas = new AddressBookAreasFilter();
        noAreas.setSelectedAreas(Collections.<SelectedArea>emptyList());
        final AddressBookAreasFilter nullArea = new AddressBookAreasFilter();
        nullArea.setSelectedAreas(Collections.<SelectedArea>singletonList(null));
        final AddressBookAreasFilter partialBox = new AddressBookAreasFilter();
        BoundingBox box = box();
        box.setRight(null);
        partialBox.setBoundingBox(box);
        // Gson would send an area without a type or a geometry as {}, which draws nothing.
        final AddressBookAreasFilter emptyArea = new AddressBookAreasFilter();
        emptyArea.setSelectedAreas(Collections.singletonList(new SelectedArea()));
        SelectedArea typeOnly = new SelectedArea();
        typeOnly.setType("circle");
        typeOnly.setValue(Collections.<String, Object>emptyMap());
        SelectedArea valueOnly = new SelectedArea();
        valueOnly.setType("");
        valueOnly.setValue(Collections.<String, Object>singletonMap("distance", 500));
        final AddressBookAreasFilter incompleteAreas = new AddressBookAreasFilter();
        incompleteAreas.setSelectedAreas(Arrays.asList(typeOnly, valueOnly));
        final UpdateContactsByAreasRequest noFilter = new UpdateContactsByAreasRequest();
        final UpdateContactsByAreasRequest textOnlyUpdate = new UpdateContactsByAreasRequest();
        textOnlyUpdate.setFilter(textOnly);
        final UpdateContactsByAreasRequest emptyAreaUpdate = new UpdateContactsByAreasRequest();
        emptyAreaUpdate.setFilter(emptyArea);

        for (final AddressBookAreasFilter filter : Arrays.asList(null, new AddressBookAreasFilter(), textOnly, noAreas,
                nullArea, partialBox, emptyArea, incompleteAreas)) {
            http.expectThrows(IllegalArgumentException.class, () -> manager.removeAddressBookContactsByAreas(filter));
        }
        http.expectThrows(IllegalArgumentException.class, () -> manager.updateAddressBookContactByAreas(null));
        http.expectThrows(IllegalArgumentException.class, () -> manager.updateAddressBookContactByAreas(noFilter));
        http.expectThrows(IllegalArgumentException.class,
            () -> manager.updateAddressBookContactByAreas(textOnlyUpdate));
        http.expectThrows(IllegalArgumentException.class,
            () -> manager.updateAddressBookContactByAreas(emptyAreaUpdate));
        http.assertNoRequests();
    }

    /** Regression: one complete area let empty ({@code {}}) and {@code null} areas next to it be sent. */
    @Test
    public void oneIncompleteAreaRefusesTheWholeFilter() {
        final AddressBookManagerV5 manager = manager();
        SelectedArea circle = filter().getSelectedAreas().get(0);
        SelectedArea typeOnly = new SelectedArea();
        typeOnly.setType("circle");
        List<List<SelectedArea>> mixedLists = Arrays.asList(Arrays.asList(circle, new SelectedArea()),
                Arrays.asList(circle, null), Arrays.asList(null, circle), Arrays.asList(circle, typeOnly));

        for (List<SelectedArea> areas : mixedLists) {
            // A complete rectangle next to them does not make the incomplete area acceptable.
            for (BoundingBox box : Arrays.asList(null, box())) {
                final AddressBookAreasFilter filter = new AddressBookAreasFilter();
                filter.setSelectedAreas(areas);
                filter.setBoundingBox(box);
                final UpdateContactsByAreasRequest update = new UpdateContactsByAreasRequest();
                update.setFilter(filter);

                IllegalArgumentException error = http.expectThrows(IllegalArgumentException.class,
                    () -> manager.removeAddressBookContactsByAreas(filter));
                assertEquals("Every selected_areas entry needs a type and a value", error.getMessage());
                http.expectThrows(IllegalArgumentException.class,
                    () -> manager.updateAddressBookContactByAreas(update));
            }
        }
        http.assertNoRequests();
    }

    @Test
    public void aDrawnAreaAloneIsEnoughToDeleteByAreas() throws Exception {
        AddressBookManagerV5 manager = manager();
        respondWithQueuedJob();
        AddressBookAreasFilter areas = new AddressBookAreasFilter();
        areas.setSelectedAreas(filter().getSelectedAreas());

        assertQueuedJob(manager.removeAddressBookContactsByAreas(areas));

        http.request().assertEndpoint("DELETE", HOST, ADDRESSES_EP + "/delete-by-areas")
                .assertJson("filter.selected_areas[0].type", "circle")
                .assertJsonLacks("filter.query", "filter.bounding_box");
    }

    /** Regression: one contact with a bare date string in {@code schedule_blacklist} failed the whole list. */
    @Test
    public void scheduleBlacklistReadsEveryShapeTheSpecAllows() throws Exception {
        AddressBookManagerV5 manager = manager();
        http.respond(200, json("{'results':[{'address_id':1,'schedule_blacklist':'2026-12-25'},"
                + "{'address_id':2,'schedule_blacklist':''},"
                + "{'address_id':3,'schedule_blacklist':['2026-12-24','2026-12-31']},"
                + "{'address_id':4,'schedule_blacklist':[['2026-01-01'],'2026-01-02',null,'']},"
                + "{'address_id':5,'schedule_blacklist':null},{'address_id':6}],'total':6}"));

        List<AddressBookContactV5> contacts = manager.getContacts(new AddressBookContactsBodyRequest()).getResults();

        assertEquals(Collections.singletonList("2026-12-25"), contacts.get(0).getScheduleBlacklist());
        assertEquals(Collections.<String>emptyList(), contacts.get(1).getScheduleBlacklist());
        assertEquals(Arrays.asList("2026-12-24", "2026-12-31"), contacts.get(2).getScheduleBlacklist());
        assertEquals(Arrays.asList("2026-01-01", "2026-01-02"), contacts.get(3).getScheduleBlacklist());
        assertNull(contacts.get(4).getScheduleBlacklist());
        assertNull(contacts.get(5).getScheduleBlacklist());
    }

    @Test
    public void scheduleBlacklistIsSentAsAnArrayAndLeftOutWhenNull() throws Exception {
        AddressBookManagerV5 manager = manager();
        http.respondToAll(200, CONTACT);
        AddressBookContactV5 withDates = contact();
        withDates.setScheduleBlacklist(Arrays.asList("2026-12-24", "2026-12-31"));

        manager.addContact(withDates);
        manager.addContact(contact());

        http.request(0).assertJson("schedule_blacklist[0]", "2026-12-24")
                .assertJson("schedule_blacklist[1]", "2026-12-31");
        http.request(1).assertJsonLacks("schedule_blacklist");
    }

    @Test
    public void aScheduleBlacklistThatIsNotDatesFailsTheParse() {
        final AddressBookManagerV5 manager = manager();
        http.respond(200, json("{'results':[{'address_id':1,'schedule_blacklist':{'start':'2026-12-24'}}]}"))
                .respond(200, json("{'results':[{'address_id':1,'schedule_blacklist':[true]}]}"));

        http.expectApiException(() -> manager.getContacts(new AddressBookContactsBodyRequest()));
        http.expectApiException(() -> manager.getContacts(new AddressBookContactsBodyRequest()));
    }

    /** Regression: the answer was read as {@code data}; the spec names it {@code custom_fields}. */
    @Test
    public void customFieldsAndDepots() throws Exception {
        AddressBookManagerV5 manager = manager();
        http.respond(200, json("{'custom_fields':[{'label':'Gate code','value':'custom_data.gate_code',"
                + "'kind':'dynamic','type':'string','operators_exclude':['between']}]}"))
                .respond(200, "[" + CONTACT + "]");

        CustomFieldsResponse fields = manager.getCustomFields();
        AddressBookContactV5[] depots = manager.getDepots();

        http.request(0).assertEndpoint("GET", HOST, ADDRESSES_EP + "/custom-fields").assertNoBody();
        http.request(1).assertEndpoint("GET", HOST, ADDRESSES_EP + "/depots").assertNoBody();
        CustomField field = fields.getCustomFields().get(0);
        assertEquals("custom_data.gate_code", field.getValue());
        assertEquals("dynamic", field.getKind());
        assertEquals(Collections.singletonList("between"), field.getOperatorsExclude());
        assertEquals(1, depots.length);
    }

    /** Regression: the export body sent {@code filters}, {@code columns} and {@code format}; the spec reads these. */
    @Test
    public void exportsSendTheSpecBodiesAndAcceptAQueuedJob() throws Exception {
        AddressBookManagerV5 manager = manager();
        respondWithQueuedJob();
        http.respond(200, STATUS_TRUE);
        respondWithQueuedJob();
        AddressExportRequest byIds = new AddressExportRequest();
        byIds.setIds(Arrays.asList(12345L, 12346L));
        byIds.setFilename("contacts");
        byIds.setExtension("xlsx");
        byIds.setTimezone("America/New_York");
        AddressExportByAreasFilter byAreas = new AddressExportByAreasFilter();
        byAreas.setQuery("Bakery");
        byAreas.setBoundingBox(box());
        byAreas.setFilename("area-contacts");
        byAreas.setExtension("csv");
        AddressExportByAreaIdsRequest byAreaIds = new AddressExportByAreaIdsRequest();
        byAreaIds.setTerritoryIds(Collections.singletonList("C0FFEE0000000000000000000000000A"));
        byAreaIds.setFilename("territory-contacts");
        byAreaIds.setTimezone("UTC");

        AsyncJob exported = manager.exportAddresses(byIds);
        AsyncJob answered = manager.exportAddressesByAreas(byAreas);
        AsyncJob exportedByAreaIds = manager.exportAddressesByAreaIds(byAreaIds);

        http.request(0).assertEndpoint("POST", HOST, ADDRESSES_EP + "/export")
                .assertJson("ids[1]", 12346)
                .assertJson("filename", "contacts")
                .assertJson("extension", "xlsx")
                .assertJson("tz", "America/New_York")
                .assertJsonLacks("filters", "columns", "format");
        http.request(1).assertEndpoint("POST", HOST, ADDRESSES_EP + "/export-by-areas")
                .assertJson("filter.query", "Bakery")
                .assertJson("filter.bounding_box.top", 41.0)
                .assertJson("filter.filename", "area-contacts")
                .assertJson("filter.extension", "csv")
                .assertJsonLacks("filename");
        http.request(2).assertEndpoint("POST", HOST, ADDRESSES_EP + "/export-by-area-ids")
                .assertJson("territory_ids[0]", "C0FFEE0000000000000000000000000A")
                .assertJson("filename", "territory-contacts")
                .assertJson("tz", "UTC");
        assertQueuedJob(exported);
        assertEquals(200, answered.getStatusCode());
        assertNull(answered.getJobId());
        assertTrue(answered.getBodyAs(StatusResponse.class).getStatus());
        assertQueuedJob(exportedByAreaIds);
    }

    @Test
    public void anExportIsFollowedThroughItsStatusAndResult() throws Exception {
        AddressBookManagerV5 manager = manager();
        // As the live API answers: 202, no X-Job-Id, only the export status URL in Location.
        http.respondWithHeaders(202, null, "Location", "https://" + HOST + ADDRESSES_EP + "/export/status/" + JOB_ID)
                .respond(200, "\"processing\"")
                .respond(200, "address_id,address_1\n12345,100 Example St\n", "text/csv");
        AddressExportRequest request = new AddressExportRequest();
        request.setIds(Collections.singletonList(12345L));
        request.setExtension("csv");

        AsyncJob job = manager.exportAddresses(request);
        String status = manager.getExportStatus(job.getJobId());
        byte[] file = manager.getExportResult(job.getJobId());

        assertEquals(JOB_ID, job.getJobId());
        http.request(1).assertEndpoint("GET", HOST, ADDRESSES_EP + "/export/status/" + JOB_ID).assertApiKeyAsBearer()
                .assertNoBody();
        http.request(2).assertEndpoint("GET", HOST, ADDRESSES_EP + "/export/result/" + JOB_ID).assertApiKeyAsBearer()
                .assertNoBody();
        assertEquals("processing", status);
        assertEquals("address_id,address_1\n12345,100 Example St\n", new String(file, StandardCharsets.UTF_8));
    }

    /** Regression: the export file was decoded as text, which broke xls and xlsx files. */
    @Test
    public void exportResultReturnsTheBytesOfTheFileUnchanged() throws Exception {
        AddressBookManagerV5 manager = manager();
        // The start of an xlsx (ZIP) file: not valid UTF-8, so a text round trip would change it.
        byte[] xlsx = {0x50, 0x4B, 0x03, 0x04, 0x14, 0x00, 0x06, 0x00, (byte) 0x88, (byte) 0xC3, (byte) 0xFF, 0x00};
        http.respondWithBytes(200, xlsx, "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                .respondWithoutBody(200);

        assertArrayEquals(xlsx, manager.getExportResult(JOB_ID));
        assertArrayEquals(new byte[0], manager.getExportResult(JOB_ID));
        http.request(0).assertEndpoint("GET", HOST, ADDRESSES_EP + "/export/result/" + JOB_ID).assertNoBody();
    }

    @Test
    public void exportStatusKeepsAnAnswerThatIsNotAJsonString() throws Exception {
        AddressBookManagerV5 manager = manager();
        http.respond(200, json("{'status':'done'}")).respond(200, "not json", "text/plain").respondWithoutBody(204);

        assertEquals(json("{'status':'done'}"), manager.getExportStatus(JOB_ID));
        assertEquals("not json", manager.getExportStatus(JOB_ID));
        assertEquals("", manager.getExportStatus(JOB_ID));
    }

    @Test
    public void exportStatusAndResultNeedAJobIdInOneSegment() throws Exception {
        final AddressBookManagerV5 manager = manager();

        http.expectThrows(IllegalArgumentException.class, () -> manager.getExportStatus(null));
        http.expectThrows(IllegalArgumentException.class, () -> manager.getExportResult(""));
        http.expectThrows(IllegalArgumentException.class, () -> manager.getExportStatus("../secret"));
        http.expectThrows(IllegalArgumentException.class, () -> manager.getExportResult("..\\secret"));
        http.assertNoRequests();
        http.respondToAll(200, "\"done\"");
        manager.getExportStatus("a b");
        manager.getExportResult("a?b");
        assertEquals(ADDRESSES_EP + "/export/status/a%20b", http.request(0).getUri().getRawPath());
        assertEquals(ADDRESSES_EP + "/export/result/a%3Fb", http.request(1).getUri().getRawPath());
    }

    @Test
    public void jobIdOfAStartedJobFeedsTheJobStatus() throws Exception {
        AddressBookManagerV5 manager = manager();
        http.respondWithHeaders(202, null, "Location", BOOK_EP + "/job-tracker/status/" + JOB_ID)
                .respond(200, json("{'status':'processing'}"));
        AddressBookAreasFilter areas = new AddressBookAreasFilter();
        areas.setQuery("Bakery");
        areas.setBoundingBox(box());

        AsyncJob job = manager.removeAddressBookContactsByAreas(areas);
        JobStatusResponse status = manager.getJobStatus(job.getJobId());

        assertEquals(JOB_ID, job.getJobId());
        http.request(1).assertEndpoint("GET", HOST, BOOK_EP + "/job-tracker/status/" + JOB_ID);
        assertEquals("processing", status.getStatus());
    }

    @Test
    public void jobStatusAndResultPutTheJobIdInThePath() throws Exception {
        AddressBookManagerV5 manager = manager();
        http.respond(200, json("{'status':'processing'}")).respond(200, STATUS_TRUE);

        JobStatusResponse status = manager.getJobStatus("JOB-1");
        StatusResponse result = manager.getJobResult("JOB-1");

        http.request(0).assertEndpoint("GET", HOST, BOOK_EP + "/job-tracker/status/JOB-1").assertNoBody();
        http.request(1).assertEndpoint("GET", HOST, BOOK_EP + "/job-tracker/result/JOB-1").assertNoBody();
        assertEquals("processing", status.getStatus());
        assertTrue(result.getStatus());
    }

    @Test
    public void jobIdsAreRejectedWhenEmptyAndStayInOneSegment() throws Exception {
        final AddressBookManagerV5 manager = manager();
        http.expectThrows(IllegalArgumentException.class, () -> manager.getJobStatus(""));
        http.expectThrows(IllegalArgumentException.class, () -> manager.getJobResult(null));
        http.expectThrows(IllegalArgumentException.class, () -> manager.getJobResult("JOB/1"));
        http.expectThrows(IllegalArgumentException.class, () -> manager.getJobStatus("JOB\\1"));
        http.assertNoRequests();
        http.respondToAll(200, STATUS_TRUE);

        manager.getJobResult("JOB 1");

        assertEquals(BOOK_EP + "/job-tracker/result/JOB%201", http.request().getUri().getRawPath());
    }

    @Test
    public void groupsAndGroupRules() throws Exception {
        AddressBookManagerV5 manager = manager();
        http.respond(200, json("{'results':[{'group_id':'C0FFEE0000000000000000000000000B','group_name':'North',"
                + "'group_color':'92e1c0','member_id':1001,'filter':{'condition':'AND','rules':[{'id':'address_1',"
                + "'field':'address_1','operator':'contains','value':'Main'}]}}]}"))
                .respondToAll(200, CONTACTS);
        AddressBookGroupRule rule = new AddressBookGroupRule();
        rule.setId("address_1");
        rule.setField("address_1");
        rule.setOperator("contains");
        rule.setValue("Main");
        AddressBookGroupFilter rules = new AddressBookGroupFilter();
        rules.setCondition("AND");
        rules.setRules(Collections.singletonList(rule));
        AddressBookGroupRulesRequest request = new AddressBookGroupRulesRequest();
        request.setRules(rules);
        request.setBoundingBox(box());
        request.setFields(Arrays.asList("address_id", "address_1"));
        request.setLimit(100);
        request.setOffset(0);

        AddressBookGroupsResponse groups = manager.getAddressBookGroups();
        AddressBookContactsResponse matched = manager.filterContactsByGroupRules(request, "routed");
        manager.filterContactsByGroupRules(request, null);

        http.request(0).assertEndpoint("GET", HOST, BOOK_EP + "/groups").assertNoBody();
        http.request(1).assertEndpoint("POST", HOST, BOOK_EP + "/groups/filter/all")
                .assertQuery("display", "routed")
                .assertJson("rules.condition", "AND")
                .assertJson("rules.rules[0].field", "address_1")
                .assertJson("rules.rules[0].operator", "contains")
                .assertJson("rules.rules[0].value", "Main")
                .assertJson("bounding_box.top", 41.0)
                .assertJson("fields[0]", "address_id")
                .assertJson("limit", 100)
                .assertJson("offset", 0);
        http.request(2).assertNoQuery("display");
        AddressBookGroup group = groups.getResults().get(0);
        assertEquals("North", group.getGroupName());
        assertEquals(Long.valueOf(1001), group.getMemberId());
        assertEquals("Main", group.getFilter().getRules().get(0).getValue());
        assertEquals(1, matched.getResults().size());
    }

    @Test
    public void groupRulesAreRequired() {
        final AddressBookManagerV5 manager = manager();

        http.expectThrows(IllegalArgumentException.class, () -> manager.filterContactsByGroupRules(null, null));
        http.expectThrows(IllegalArgumentException.class,
            () -> manager.filterContactsByGroupRules(new AddressBookGroupRulesRequest(), "all"));
        http.assertNoRequests();
    }

    @Test
    public void disabledRedirectsAddRedirectZero() throws Exception {
        AddressBookManagerV5 manager = http.install(new AddressBookManagerV5(MockHttp.API_KEY, true));
        http.respond(200, CONTACT);

        manager.getContactById(12345L);

        http.request().assertQuery("redirect", "0");
    }

    @Test
    public void errorBecomesApiException() {
        final AddressBookManagerV5 manager = manager();
        http.respondWithFixture(400, "error_400.json");

        http.expectApiException(() -> manager.getContacts(new AddressBookContactsBodyRequest()));
    }

    @Test
    public void unexpectedListAnswerBecomesApiException() {
        final AddressBookManagerV5 manager = manager();

        for (String root : Arrays.asList("\"done\"", "42", "true")) {
            http.respond(200, root);
            APIException failure = http.expectApiException(
                    () -> manager.getContacts(new AddressBookContactsBodyRequest()));
            assertEquals(root, 200, failure.getStatusCode());
        }
    }
}
