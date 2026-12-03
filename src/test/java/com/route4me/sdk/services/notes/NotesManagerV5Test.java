package com.route4me.sdk.services.notes;

import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.testsupport.MockHttp;
import org.junit.Rule;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static com.route4me.sdk.testsupport.MockHttp.json;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Unit tests for {@link NotesManagerV5}: route notes and note custom types on the V5 API.
 */
public class NotesManagerV5Test {

    private static final String HOST = "wh.route4me.com";
    private static final String NOTES_EP = "/modules/api/v5.0/notes";
    private static final String CUSTOM_NOTE_TYPES_EP = "/modules/api/v5.0/custom-note-type";
    private static final String NOTE = json("{'note_id':9001,'note_uuid':'NOTE-UUID-1','route_id':'ROUTE-A1',"
            + "'route_destination_id':3000000002,'contents':'Left at the door',"
            + "'activity_type':'dropoff','lat':40.5,'lng':-74.5}");

    @Rule
    public final MockHttp http = new MockHttp();

    /** Returns a manager that sends its requests to the mocked client. */
    private NotesManagerV5 manager() {
        return http.install(new NotesManagerV5(MockHttp.API_KEY));
    }

    /** Builds a sample note store request with fake data. */
    private static NoteStoreRequest storeRequest() {
        NoteStoreRequest request = new NoteStoreRequest();
        request.setRouteId("ROUTE-A1");
        request.setAddressId(5002L);
        request.setNoteContents("Left at the door");
        request.setDeviceType("web");
        request.setLat(40.5);
        request.setLng(-74.5);
        request.setActivityType("dropoff");
        return request;
    }

    @Test
    public void createGetUpdateAndDeleteNote() throws Exception {
        NotesManagerV5 manager = manager();
        http.respond(200, NOTE).respond(200, NOTE).respond(200, NOTE)
                .respond(200, json("{'status':true,'note_id':9001}"));
        NoteUpdateRequest update = new NoteUpdateRequest();
        update.setNoteContents("Left with the neighbour");

        RouteNoteResource created = manager.createNote(storeRequest());
        manager.getNote("9001");
        manager.updateNote("9001", update);
        DeleteNoteResponse deleted = manager.deleteNote("9001");

        http.request(0).assertEndpoint("POST", HOST, NOTES_EP).assertApiKeyAsBearer()
                .assertJson("route_id", "ROUTE-A1")
                .assertJson("address_id", 5002)
                .assertJson("strNoteContents", "Left at the door")
                .assertJson("device_type", "web")
                .assertJson("dev_lat", 40.5)
                .assertJson("dev_lng", -74.5)
                .assertJson("strUpdateType", "dropoff")
                .assertJsonLacks("lat", "lng", "activity_type");
        http.request(1).assertEndpoint("GET", HOST, NOTES_EP + "/9001").assertNoBody();
        http.request(2).assertEndpoint("POST", HOST, NOTES_EP + "/9001")
                .assertJson("strNoteContents", "Left with the neighbour");
        http.request(3).assertEndpoint("DELETE", HOST, NOTES_EP + "/9001").assertNoBody();
        assertEquals("NOTE-UUID-1", created.getNoteUuid());
        assertEquals("64-bit stop IDs", Long.valueOf(3000000002L), created.getRouteDestinationId());
        assertEquals(Long.valueOf(9001), deleted.getNoteId());
    }

    @Test
    public void noteAndAddressIdsBeyondTheIntRangeAreRead() throws Exception {
        NotesManagerV5 manager = manager();
        http.respond(200, json("{'note_id':3000000001,'route_destination_id':3000000002}"))
                .respond(200, json("{'status':true,'note_id':3000000001}"));
        NoteStoreRequest request = storeRequest();
        request.setAddressId(3000000002L);

        RouteNoteResource created = manager.createNote(request);
        DeleteNoteResponse deleted = manager.deleteNote("3000000001");

        http.request(0).assertJson("address_id", 3000000002L);
        assertEquals(Long.valueOf(3000000001L), created.getNoteId());
        assertEquals(Long.valueOf(3000000001L), deleted.getNoteId());
    }

    @Test
    public void notesByRouteAndByDestinationSendPaging() throws Exception {
        NotesManagerV5 manager = manager();
        http.respondToAll(200, "{\"data\":[" + NOTE + "],\"current_page\":1,\"total\":1,\"per_page\":15}");

        RouteNoteCollection byRoute = manager.getNotesByRoute("ROUTE-A1", 1, 15);
        manager.getNotesByRoute("ROUTE-A1", null, null);
        manager.getNotesByDestination("5002", 2, 5);

        http.request(0).assertEndpoint("GET", HOST, NOTES_EP + "/route/ROUTE-A1")
                .assertQuery("page", "1").assertQuery("per_page", "15");
        http.request(1).assertNoQuery("page").assertNoQuery("per_page");
        http.request(2).assertEndpoint("GET", HOST, NOTES_EP + "/destination/5002")
                .assertQuery("page", "2").assertQuery("per_page", "5");
        assertEquals("Left at the door", byRoute.getData().get(0).getContents());
        assertEquals(Integer.valueOf(1), byRoute.getTotal());
    }

    @Test
    public void noteCustomTypesListAndCreate() throws Exception {
        NotesManagerV5 manager = manager();
        http.respondToAll(200, json("{'data':[{'note_custom_type_id':3,'note_custom_type':'Reason',"
                + "'note_custom_type_values':['Closed','Moved']}]}"));
        NoteCustomTypeStoreRequest request = new NoteCustomTypeStoreRequest();
        request.setNoteCustomType("Reason");
        request.setNoteCustomTypeValues(Arrays.asList("Closed", "Moved"));

        NoteCustomTypeCollection types = manager.getNoteCustomTypes();
        manager.createNoteCustomType(request);

        http.request(0).assertEndpoint("GET", HOST, NOTES_EP + "/custom-types");
        http.request(1).assertEndpoint("POST", HOST, NOTES_EP + "/custom-types")
                .assertJson("note_custom_type", "Reason")
                .assertJson("note_custom_type_values[1]", "Moved");
        assertEquals("Moved", types.getData().get(0).getNoteCustomTypeValues().get(1));
    }

    @Test
    public void allCustomNoteTypesReadsTheUnwrappedArrayWithBearerAuthentication() throws Exception {
        NotesManagerV5 manager = manager();
        http.respond(200, json("[{'note_custom_type_id':3000000001,'note_custom_type':'Reason',"
                + "'root_owner_member_id':3000000002,'note_custom_type_values':['Closed','Moved']} ]"));

        List<CustomNoteType> types = manager.getAllCustomNoteTypes();

        http.request().assertEndpoint("GET", HOST, CUSTOM_NOTE_TYPES_EP).assertApiKeyAsBearer()
                .assertNoQuery("api_key").assertNoBody();
        assertEquals(1, types.size());
        assertEquals(Long.valueOf(3000000001L), types.get(0).getNoteCustomTypeId());
        assertEquals(Long.valueOf(3000000002L), types.get(0).getRootOwnerMemberId());
        assertEquals("Reason", types.get(0).getNoteCustomType());
        assertEquals(Arrays.asList("Closed", "Moved"), types.get(0).getNoteCustomTypeValues());
    }

    @Test
    public void allCustomNoteTypesHandlesEmptyResponsesAndRejectsTheOtherEndpointsShape() throws Exception {
        NotesManagerV5 manager = manager();
        http.respond(200, "[]").respondWithoutBody(204).respond(200, json("{'data':[]}"));

        assertTrue(manager.getAllCustomNoteTypes().isEmpty());
        assertTrue(manager.getAllCustomNoteTypes().isEmpty());
        http.expectApiException(() -> manager.getAllCustomNoteTypes());
    }

    @Test
    public void addCustomNoteTypeSendsTypeAndValuesAndReadsTheResult() throws Exception {
        NotesManagerV5 manager = manager();
        http.respond(200, json("{'result':'OK','affected':1}"));
        CustomNoteTypeRequest request = new CustomNoteTypeRequest();
        request.setNoteCustomType("Reason");
        request.setNoteCustomTypeValues(Arrays.asList("Closed", "Moved"));
        request.setNoteCustomFieldType(1);

        CustomNoteTypeResponse result = manager.addCustomNoteType(request);

        http.request().assertEndpoint("POST", HOST, CUSTOM_NOTE_TYPES_EP).assertApiKeyAsBearer()
                .assertNoQuery("api_key").assertContentType("application/json")
                .assertJson("type", "Reason").assertJson("values[0]", "Closed").assertJson("values[1]", "Moved")
                .assertJsonLacks("note_custom_type", "note_custom_type_values", "note_custom_field_type");
        assertEquals("OK", result.getResult());
        assertEquals(Integer.valueOf(1), result.getAffected());
        assertEquals(Integer.valueOf(1), request.getNoteCustomFieldType());
    }

    @Test
    public void addCustomNoteTypeRejectsMissingNamesAndValuesBeforeSending() {
        NotesManagerV5 manager = manager();
        CustomNoteTypeRequest request = new CustomNoteTypeRequest();
        request.setNoteCustomTypeValues(Collections.singletonList("Closed"));

        http.expectThrows(IllegalArgumentException.class, () -> manager.addCustomNoteType(null));
        http.expectThrows(IllegalArgumentException.class, () -> manager.addCustomNoteType(request));
        request.setNoteCustomType("");
        http.expectThrows(IllegalArgumentException.class, () -> manager.addCustomNoteType(request));
        request.setNoteCustomType(" \t");
        http.expectThrows(IllegalArgumentException.class, () -> manager.addCustomNoteType(request));
        request.setNoteCustomType("Reason");
        request.setNoteCustomTypeValues(null);
        http.expectThrows(IllegalArgumentException.class, () -> manager.addCustomNoteType(request));
        request.setNoteCustomTypeValues(Collections.<String>emptyList());
        http.expectThrows(IllegalArgumentException.class, () -> manager.addCustomNoteType(request));
        request.setNoteCustomTypeValues(Arrays.asList("Closed", null));
        http.expectThrows(IllegalArgumentException.class, () -> manager.addCustomNoteType(request));
        http.assertNoRequests();
    }

    @Test
    public void accountCustomNoteTypesPreserveHttpErrors() {
        NotesManagerV5 manager = manager();
        http.respond(403, json("{'error':'Not allowed'}"))
                .respond(406, json("{'code':406,'messages':{'type':['Already exists']}}"));
        CustomNoteTypeRequest request = new CustomNoteTypeRequest();
        request.setNoteCustomType("Reason");
        request.setNoteCustomTypeValues(Collections.singletonList("Closed"));

        APIException listError = http.expectApiException(() -> manager.getAllCustomNoteTypes());
        APIException createError = http.expectApiException(() -> manager.addCustomNoteType(request));

        assertEquals(403, listError.getStatusCode());
        assertEquals(406, createError.getStatusCode());
        assertEquals(Collections.singletonList("Already exists"), createError.getMessages().get("type"));
    }

    @Test
    public void addCustomNoteTypeHandlesNoContentAndMalformedReplies() throws Exception {
        NotesManagerV5 manager = manager();
        http.respondWithoutBody(204).respond(200, "{\"result\":");
        CustomNoteTypeRequest request = new CustomNoteTypeRequest();
        request.setNoteCustomType("Reason");
        request.setNoteCustomTypeValues(Collections.singletonList("Closed"));

        assertNull(manager.addCustomNoteType(request));
        http.expectApiException(() -> manager.addCustomNoteType(request));
    }

    @Test
    public void bulkCreateNotesPostsTheNotes() throws Exception {
        NotesManagerV5 manager = manager();
        http.respond(200, json("{'status':true,'async':false}"));
        NoteStoreBulkRequest request = new NoteStoreBulkRequest();
        request.setNotes(Collections.singletonList(storeRequest()));

        BulkNotesResponse response = manager.bulkCreateNotes(request);

        http.request().assertEndpoint("POST", HOST, NOTES_EP + "/bulk-create")
                .assertJson("notes[0].strNoteContents", "Left at the door");
        assertTrue(response.getStatus());
    }

    @Test
    public void createNoteSendsTheOptionalSpecFields() throws Exception {
        NotesManagerV5 manager = manager();
        http.respond(200, NOTE);
        NoteStoreRequest request = storeRequest();
        request.setDestinationUuid("DEST-UUID-1");
        request.setRemoteSpeed(12.5);
        request.setRemoteAltitude(30.0);
        request.setCustomNoteType(Collections.singletonList("Closed"));
        request.setUtcTime(1761040000L);
        request.setWorkflowId("WF-1");
        request.setWorkflowActionId("WF-ACTION-1");

        manager.createNote(request);

        http.request().assertEndpoint("POST", HOST, NOTES_EP)
                .assertJson("destination_uuid", "DEST-UUID-1")
                .assertJson("remote_speed", 12.5)
                .assertJson("remote_altitude", 30.0)
                .assertJson("custom_note_type[0]", "Closed")
                .assertJson("utc_time", 1761040000L)
                .assertJson("workflow_id", "WF-1")
                .assertJson("workflow_action_id", "WF-ACTION-1");
    }

    @Test
    public void createNoteRequiresTheRouteAndTheContents() {
        final NotesManagerV5 manager = manager();
        final NoteStoreRequest noRoute = storeRequest();
        noRoute.setRouteId("");
        final NoteStoreRequest noContents = storeRequest();
        noContents.setNoteContents(null);

        http.expectThrows(IllegalArgumentException.class, () -> manager.createNote(null));
        http.expectThrows(IllegalArgumentException.class, () -> manager.createNote(noRoute));
        http.expectThrows(IllegalArgumentException.class, () -> manager.createNote(noContents));
        http.assertNoRequests();
    }

    @Test
    public void updateNoteSendsTheSpecFields() throws Exception {
        NotesManagerV5 manager = manager();
        http.respond(200, NOTE);
        NoteUpdateRequest update = new NoteUpdateRequest();
        update.setUpdateType("pickup");
        update.setDeviceType("web");
        update.setCustomNoteType(Collections.singletonList("Moved"));

        manager.updateNote("9001", update);

        http.request().assertEndpoint("POST", HOST, NOTES_EP + "/9001")
                .assertJson("strUpdateType", "pickup")
                .assertJson("device_type", "web")
                .assertJson("custom_note_type[0]", "Moved")
                .assertJsonLacks("strNoteContents");
        http.expectThrows(IllegalArgumentException.class, () -> manager.updateNote("9001", null));
    }

    @Test
    public void noteIdsAreRejectedWhenEmptyAndEncodedAsOneSegment() throws Exception {
        final NotesManagerV5 manager = manager();
        final NoteUpdateRequest update = new NoteUpdateRequest();

        http.expectThrows(IllegalArgumentException.class, () -> manager.getNote(""));
        http.expectThrows(IllegalArgumentException.class, () -> manager.updateNote(null, update));
        http.expectThrows(IllegalArgumentException.class, () -> manager.deleteNote(""));
        http.expectThrows(IllegalArgumentException.class, () -> manager.getNotesByRoute("", null, null));
        http.expectThrows(IllegalArgumentException.class, () -> manager.getNotesByDestination(null, null, null));
        http.expectThrows(IllegalArgumentException.class, () -> manager.updateNote("a/b", update));
        http.expectThrows(IllegalArgumentException.class, () -> manager.deleteNote("a\\b"));
        http.assertNoRequests();

        http.respondToAll(200, NOTE);
        manager.updateNote("a b", update);
        manager.deleteNote("a?b");

        assertEquals(NOTES_EP + "/a%20b", http.request(0).getUri().getRawPath());
        assertEquals(NOTES_EP + "/a%3Fb", http.request(1).getUri().getRawPath());
    }

    @Test
    public void noteCustomTypeCreateSendsTheFieldTypeAndChecksTheRequiredFields() throws Exception {
        final NotesManagerV5 manager = manager();
        final NoteCustomTypeStoreRequest noValues = new NoteCustomTypeStoreRequest();
        noValues.setNoteCustomType("Reason");
        noValues.setNoteCustomTypeValues(Collections.<String>emptyList());
        final NoteCustomTypeStoreRequest noName = new NoteCustomTypeStoreRequest();
        noName.setNoteCustomTypeValues(Collections.singletonList("Closed"));

        http.expectThrows(IllegalArgumentException.class, () -> manager.createNoteCustomType(null));
        http.expectThrows(IllegalArgumentException.class, () -> manager.createNoteCustomType(noValues));
        http.expectThrows(IllegalArgumentException.class, () -> manager.createNoteCustomType(noName));
        http.assertNoRequests();

        http.respond(200, json("{'data':[]}"));
        NoteCustomTypeStoreRequest request = new NoteCustomTypeStoreRequest();
        request.setNoteCustomType("Gate code");
        request.setNoteCustomTypeValues(Collections.singletonList("1234"));
        request.setNoteCustomFieldType(2);
        manager.createNoteCustomType(request);

        http.request().assertEndpoint("POST", HOST, NOTES_EP + "/custom-types")
                .assertJson("note_custom_field_type", 2);
    }

    @Test
    public void bulkCreateNotesSendsTheDeviceAndChecksEveryNote() throws Exception {
        final NotesManagerV5 manager = manager();
        final NoteStoreBulkRequest empty = new NoteStoreBulkRequest();
        empty.setNotes(Collections.<NoteStoreRequest>emptyList());
        final NoteStoreRequest bad = storeRequest();
        bad.setNoteContents("");
        final NoteStoreBulkRequest oneBad = new NoteStoreBulkRequest();
        oneBad.setNotes(Arrays.asList(storeRequest(), bad));

        http.expectThrows(IllegalArgumentException.class, () -> manager.bulkCreateNotes(null));
        http.expectThrows(IllegalArgumentException.class, () -> manager.bulkCreateNotes(empty));
        http.expectThrows(IllegalArgumentException.class, () -> manager.bulkCreateNotes(oneBad));
        http.assertNoRequests();

        http.respond(200, json("{'status':true,'async':true}"));
        NoteStoreRequest withUpload = storeRequest();
        withUpload.setUploadId("UPLOAD-1");
        NoteStoreBulkRequest request = new NoteStoreBulkRequest();
        request.setNotes(Collections.singletonList(withUpload));
        request.setDeviceType("web");
        BulkNotesResponse response = manager.bulkCreateNotes(request);

        http.request().assertEndpoint("POST", HOST, NOTES_EP + "/bulk-create")
                .assertJson("device_type", "web")
                .assertJson("notes[0].upload_id", "UPLOAD-1");
        assertTrue(response.getAsync());
    }

    @Test
    public void disabledRedirectsAddRedirectZero() throws Exception {
        NotesManagerV5 manager = http.install(new NotesManagerV5(MockHttp.API_KEY, true));
        http.respond(200, NOTE);

        manager.getNote("9001");

        http.request().assertQuery("redirect", "0");
    }

    @Test
    public void errorBecomesApiException() {
        final NotesManagerV5 manager = manager();
        http.respondWithFixture(400, "error_400.json");

        http.expectApiException(() -> manager.getNote("9001"));
    }
}
