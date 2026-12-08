package com.route4me.sdk.services.teamfiles;

import com.google.gson.JsonElement;
import com.route4me.sdk.Manager;
import com.route4me.sdk.RequestMethod;
import com.route4me.sdk.exception.APIException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.apache.http.HttpEntity;
import org.apache.http.entity.ByteArrayEntity;

/** Uploads files to team storage through the V5 API on {@code wh.route4me.com}. */
public class TeamFilesManager extends Manager {
    private static final String FILES_EP = V5_BASE + "/team/files";
    private static final String CRLF = "\r\n";
    private static final int MAX_BODY_SIZE = Integer.MAX_VALUE - 8;

    /**
     * Creates a manager that sends its requests with an API key.
     *
     * @param apiKey the Route4Me API key, sent as a bearer token
     */
    public TeamFilesManager(String apiKey) {
        super(apiKey);
    }

    /**
     * Uploads a team file: {@code POST https://wh.route4me.com/modules/api/v5.0/team/files}, as
     * {@code multipart/form-data} with the binary {@code upload_file} part and an optional {@code tags} text part.
     * Tags are sent unchanged; this method does not split or JSON-encode them.
     *
     * <p>The file and request body are held in memory, requiring about twice the file size while the upload runs.
     *
     * @param fileName the file name; quotes, backslashes and control characters are replaced by underscores
     * @param content the file bytes; an empty file is allowed
     * @param tags the tags string, or {@code null} to omit the part
     * @return the decoded JSON string from the server; {@code null} for an empty body or JSON {@code null}
     * @throws IllegalArgumentException if the file name is null or blank, the content is null, or the multipart body
     *                                  is too large for one array (about 2 GB)
     * @throws APIException if the request fails, the server answers with an error status or a non-string JSON value
     */
    public String uploadTeamFile(String fileName, byte[] content, String tags) throws APIException {
        JsonElement response = this.makeRequest(RequestMethod.POST, v5Builder(FILES_EP),
                multipart(fileName, content, tags), JsonElement.class);
        if (response == null || response.isJsonNull()) {
            return null;
        }
        if (!response.isJsonPrimitive() || !response.getAsJsonPrimitive().isString()) {
            throw new APIException("The team file upload response is not a JSON string");
        }
        return response.getAsString();
    }

    /** Builds the multipart body, preserving the file bytes and the UTF-8 tags text. */
    private static HttpEntity multipart(String fileName, byte[] content, String tags) {
        if (fileName == null || fileName.trim().isEmpty() || content == null) {
            throw new IllegalArgumentException("The file name and content are required");
        }
        String boundary = "Route4MeSDK" + UUID.randomUUID().toString().replace("-", "");
        StringBuilder safeName = new StringBuilder();
        for (int i = 0; i < fileName.length(); i++) {
            char value = fileName.charAt(i);
            safeName.append(value == '"' || value == '\\' || Character.isISOControl(value) ? '_' : value);
        }
        String head = "--" + boundary + CRLF
                + "Content-Disposition: form-data; name=\"upload_file\"; filename=\"" + safeName + "\"" + CRLF
                + "Content-Type: application/octet-stream" + CRLF + CRLF;
        String tail = CRLF;
        if (tags != null) {
            tail += "--" + boundary + CRLF
                    + "Content-Disposition: form-data; name=\"tags\"" + CRLF
                    + "Content-Type: text/plain; charset=UTF-8" + CRLF + CRLF
                    + tags + CRLF;
        }
        tail += "--" + boundary + "--" + CRLF;
        byte[] headBytes = head.getBytes(StandardCharsets.UTF_8);
        byte[] tailBytes = tail.getBytes(StandardCharsets.UTF_8);
        long size = (long) headBytes.length + content.length + tailBytes.length;
        if (size > MAX_BODY_SIZE) {
            throw new IllegalArgumentException("The file is too large to upload in one request");
        }
        byte[] body = new byte[(int) size];
        System.arraycopy(headBytes, 0, body, 0, headBytes.length);
        System.arraycopy(content, 0, body, headBytes.length, content.length);
        System.arraycopy(tailBytes, 0, body, headBytes.length + content.length, tailBytes.length);
        ByteArrayEntity entity = new ByteArrayEntity(body);
        entity.setContentType("multipart/form-data; boundary=" + boundary);
        return entity;
    }
}
