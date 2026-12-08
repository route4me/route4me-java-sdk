package com.route4me.sdk.services.teamfiles;

import com.route4me.sdk.testsupport.CapturedRequest;
import com.route4me.sdk.testsupport.MockHttp;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import org.junit.Rule;
import org.junit.Test;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** Unit tests for multipart team file uploads, with no live service calls. */
public class TeamFilesManagerTest {
    private static final String HOST = "wh.route4me.com";
    private static final String FILES_EP = "/modules/api/v5.0/team/files";
    private static final byte[] CONTENT = new byte[] {0, 1, 13, 10, 65, 127, (byte) 0x80, (byte) 0xff};

    @Rule
    public final MockHttp http = new MockHttp();

    /** Returns a manager that sends its requests to the mocked client. */
    private TeamFilesManager manager() {
        return http.install(new TeamFilesManager(MockHttp.API_KEY));
    }

    /** Reads the multipart boundary from the captured content type. */
    private static String boundary(CapturedRequest request) {
        request.assertContentType("multipart/form-data");
        String contentType = request.effectiveContentType();
        return contentType.substring(contentType.indexOf("boundary=") + "boundary=".length());
    }

    @Test
    public void uploadTeamFileSendsFileAndTagsAsSeparatePartsAndDecodesTheString() throws Exception {
        TeamFilesManager manager = manager();
        http.respond(200, "\"team-file-17\\nready\"");
        String tags = "north, fragile \"handle\"\r\ncaf\u00e9";

        String result = manager.uploadTeamFile("delivery.bin", CONTENT.clone(), tags);

        CapturedRequest request = http.request();
        request.assertEndpoint("POST", HOST, FILES_EP).assertApiKeyAsBearer()
                .assertNoQuery("tags").assertNoQuery("upload_file");
        String boundary = boundary(request);
        String header = "--" + boundary + "\r\n"
                + "Content-Disposition: form-data; name=\"upload_file\"; filename=\"delivery.bin\"\r\n"
                + "Content-Type: application/octet-stream\r\n\r\n";
        String trailer = "\r\n--" + boundary + "\r\n"
                + "Content-Disposition: form-data; name=\"tags\"\r\n"
                + "Content-Type: text/plain; charset=UTF-8\r\n\r\n"
                + tags + "\r\n--" + boundary + "--\r\n";
        ByteArrayOutputStream expected = new ByteArrayOutputStream();
        expected.write(header.getBytes(StandardCharsets.UTF_8));
        expected.write(CONTENT);
        expected.write(trailer.getBytes(StandardCharsets.UTF_8));
        assertArrayEquals(expected.toByteArray(), request.getBodyBytes());
        assertEquals("team-file-17\nready", result);
    }

    @Test
    public void nullTagsAreOmittedWhileEmptyTagsAndAnEmptyFileAreAllowed() throws Exception {
        TeamFilesManager manager = manager();
        http.respondToAll(200, "\"uploaded\"");

        manager.uploadTeamFile("one.bin", CONTENT, null);
        manager.uploadTeamFile("empty.bin", new byte[0], "");

        String firstBoundary = boundary(http.request(0));
        assertFalse(http.request(0).getBody().contains("name=\"tags\""));
        assertTrue(http.request(0).getBody().endsWith("\r\n--" + firstBoundary + "--\r\n"));
        String secondBoundary = boundary(http.request(1));
        assertTrue(http.request(1).getBody().contains("name=\"tags\"\r\n"
                + "Content-Type: text/plain; charset=UTF-8\r\n\r\n\r\n--" + secondBoundary + "--\r\n"));
        assertFalse(firstBoundary.equals(secondBoundary));
    }

    @Test
    public void fileNameCannotInjectPartHeadersAndUnicodeIsPreserved() throws Exception {
        TeamFilesManager manager = manager();
        http.respond(200, "\"uploaded\"");

        manager.uploadTeamFile("a\"b\r\nc\\d" + (char) 0 + "-caf\u00e9.bin", CONTENT, null);

        assertTrue(http.request().getBody().contains("filename=\"a_b__c_d_-caf\u00e9.bin\"\r\n"));
    }

    @Test
    public void missingFileInputsFailBeforeSending() {
        final TeamFilesManager manager = manager();

        http.expectThrows(IllegalArgumentException.class, () -> manager.uploadTeamFile(null, CONTENT, null));
        http.expectThrows(IllegalArgumentException.class, () -> manager.uploadTeamFile(" ", CONTENT, null));
        http.expectThrows(IllegalArgumentException.class, () -> manager.uploadTeamFile("file.bin", null, null));

        http.assertNoRequests();
    }

    @Test
    public void emptyAndNullResponsesReturnNull() throws Exception {
        TeamFilesManager manager = manager();
        http.respond(204, "").respond(200, "null");

        assertNull(manager.uploadTeamFile("file.bin", CONTENT, null));
        assertNull(manager.uploadTeamFile("file.bin", CONTENT, null));
    }

    @Test
    public void unexpectedResponseShapesAndHttpErrorsBecomeApiExceptions() {
        final TeamFilesManager manager = manager();
        http.respond(200, "{}").respond(200, "17").respond(200, "true").respond(200, "[]")
                .respondWithFixture(400, "error_400.json");

        for (int i = 0; i < 5; i++) {
            http.expectApiException(() -> manager.uploadTeamFile("file.bin", CONTENT, null));
        }
    }
}
