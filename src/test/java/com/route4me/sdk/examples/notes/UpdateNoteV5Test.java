package com.route4me.sdk.examples.notes;

import com.route4me.sdk.services.notes.NotesManagerV5;
import com.route4me.sdk.services.notes.RouteNoteResource;
import com.route4me.sdk.testsupport.MockHttp;
import org.junit.Rule;
import org.junit.Test;

import static com.route4me.sdk.testsupport.MockHttp.json;
import static org.junit.Assert.assertEquals;

public class UpdateNoteV5Test {
    private static final String HOST = "wh.route4me.com";
    private static final String NOTE_PATH = "/modules/api/v5.0/notes/9001";

    @Rule
    public final MockHttp http = new MockHttp();

    @Test
    public void readsAndPreservesActivityAndDeviceBeforeReplacingContents() throws Exception {
        http.respond(200, json("{'note_id':9001,'activity_type':'dropoff','device_type':'iphone'}"))
                .respond(200, json("{'note_id':9001,'contents':'At reception'}"));
        try (NotesManagerV5 manager = http.install(new NotesManagerV5(MockHttp.API_KEY))) {
            RouteNoteResource updated = UpdateNoteV5.replaceContents(manager, 9001L, "At reception");
            assertEquals("At reception", updated.getContents());
        }
        http.request(0).assertEndpoint("GET", HOST, NOTE_PATH).assertApiKeyAsBearer().assertNoBody();
        http.request(1).assertEndpoint("POST", HOST, NOTE_PATH).assertApiKeyAsBearer()
                .assertJson("strNoteContents", "At reception").assertJson("strUpdateType", "dropoff")
                .assertJson("device_type", "iphone").assertJsonLacks("activity_type");
    }

    @Test
    public void leavesAnEmptyActivityTypeUnset() throws Exception {
        http.respond(200, json("{'note_id':9001,'activity_type':' ','device_type':'web'}"))
                .respond(200, json("{'note_id':9001}"));
        try (NotesManagerV5 manager = http.install(new NotesManagerV5(MockHttp.API_KEY))) {
            UpdateNoteV5.replaceContents(manager, 9001L, "At reception");
        }
        http.request(1).assertJson("device_type", "web").assertJsonLacks("strUpdateType");
    }

    @Test
    public void refusesToUpdateWithoutTheRequestedNote() throws Exception {
        http.respondWithoutBody(200).respond(200, json("{'note_id':1234}"));
        try (NotesManagerV5 manager = http.install(new NotesManagerV5(MockHttp.API_KEY))) {
            http.expectApiException(() -> UpdateNoteV5.replaceContents(manager, 9001L, "At reception"));
            http.expectApiException(() -> UpdateNoteV5.replaceContents(manager, 9001L, "At reception"));
        }
        assertEquals(2, http.requestCount());
        http.request(0).assertEndpoint("GET", HOST, NOTE_PATH);
        http.request(1).assertEndpoint("GET", HOST, NOTE_PATH);
    }
}
