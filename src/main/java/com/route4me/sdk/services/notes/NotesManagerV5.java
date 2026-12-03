package com.route4me.sdk.services.notes;

import com.route4me.sdk.Manager;
import com.route4me.sdk.RequestMethod;
import com.route4me.sdk.exception.APIException;
import org.apache.http.HttpEntity;
import org.apache.http.client.utils.URIBuilder;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Manages route and destination notes, and account custom note types, through the V5 API ({@code
 * https://wh.route4me.com/modules/api/v5.0}).
 */
public class NotesManagerV5 extends Manager {
    private static final String NOTES_EP = V5_BASE + "/notes";
    private static final String NOTES_CUSTOM_TYPES_EP = NOTES_EP + "/custom-types";
    private static final String NOTES_BULK_CREATE_EP = NOTES_EP + "/bulk-create";
    private static final String CUSTOM_NOTE_TYPES_EP = V5_BASE + "/custom-note-type";

    /**
     * Creates a manager that sends its requests with an API key.
     *
     * @param apiKey the Route4Me API key, sent as a bearer token
     */
    public NotesManagerV5(String apiKey) {
        super(apiKey);
    }

    /**
     * Creates a manager that sends its requests with an API key, and may refuse redirects.
     *
     * @param apiKey the Route4Me API key, sent as a bearer token
     * @param disableRedirects {@code true} to add {@code redirect=0} to every request and not follow redirects
     */
    public NotesManagerV5(String apiKey, boolean disableRedirects) {
        super(apiKey, disableRedirects);
    }

    /**
     * Adds a note: {@code POST https://wh.route4me.com/modules/api/v5.0/notes}, with the request as the JSON body.
     *
     * @param request the route, destination and text; the spec requires {@code route_id} and {@code strNoteContents}
     * @return the added note
     * @throws IllegalArgumentException if {@code request} is {@code null} or a required field is missing
     * @throws APIException if the request fails, the server answers with an error status or the answer cannot be parsed
     */
    public RouteNoteResource createNote(NoteStoreRequest request) throws APIException {
        requireNote(request, "The note");
        return this.makeRequest(RequestMethod.POST, v5Builder(NOTES_EP), this.gson.toJson(request),
                RouteNoteResource.class);
    }

    /**
     * Gets one note: {@code GET https://wh.route4me.com/modules/api/v5.0/notes/{noteId}}.
     *
     * @param noteId the note ID
     * @return the note
     * @throws IllegalArgumentException if {@code noteId} is {@code null}, empty, {@code .} or {@code ..}, or contains
     *     {@code /}, {@code \} or {@code ;}
     * @throws APIException if the request fails, the server answers with an error status or the answer cannot be parsed
     */
    public RouteNoteResource getNote(String noteId) throws APIException {
        return this.makeRequest(RequestMethod.GET, v5Builder(NOTES_EP, noteId), (HttpEntity) null,
                RouteNoteResource.class);
    }

    /**
     * Updates a note: {@code POST https://wh.route4me.com/modules/api/v5.0/notes/{noteId}}, with the request as the
     * JSON body.
     *
     * @param noteId the note ID
     * @param request the new text or attachment
     * @return the updated note
     * @throws IllegalArgumentException if {@code noteId} is {@code null}, empty, {@code .} or {@code ..}, or contains
     *     {@code /}, {@code \} or {@code ;}, or {@code request} is {@code null}
     * @throws APIException if the request fails, the server answers with an error status or the answer cannot be parsed
     */
    public RouteNoteResource updateNote(String noteId, NoteUpdateRequest request) throws APIException {
        if (request == null) {
            throw new IllegalArgumentException("The note update must not be null");
        }
        return this.makeRequest(RequestMethod.POST, v5Builder(NOTES_EP, noteId), this.gson.toJson(request),
                RouteNoteResource.class);
    }

    /**
     * Deletes a note: {@code DELETE https://wh.route4me.com/modules/api/v5.0/notes/{noteId}}.
     *
     * @param noteId the note ID
     * @return whether it was deleted
     * @throws IllegalArgumentException if {@code noteId} is {@code null}, empty, {@code .} or {@code ..}, or contains
     *     {@code /}, {@code \} or {@code ;}
     * @throws APIException if the request fails, the server answers with an error status or the answer cannot be parsed
     */
    public DeleteNoteResponse deleteNote(String noteId) throws APIException {
        return this.makeRequest(RequestMethod.DELETE, v5Builder(NOTES_EP, noteId), "", DeleteNoteResponse.class);
    }

    /**
     * Lists the notes of a route, one page at a time: {@code GET
     * https://wh.route4me.com/modules/api/v5.0/notes/route/{routeId}}. Every {@code null} page argument
     * is left out of the query.
     *
     * @param routeId the route ID
     * @param page the page number, from 1 ({@code page})
     * @param perPage the number of items per page ({@code per_page})
     * @return the page of notes
     * @throws IllegalArgumentException if {@code routeId} is {@code null}, empty, {@code .} or {@code ..}, or contains
     *     {@code /}, {@code \} or {@code ;}
     * @throws APIException if the request fails, the server answers with an error status or the answer cannot be parsed
     */
    public RouteNoteCollection getNotesByRoute(String routeId, Integer page, Integer perPage) throws APIException {
        URIBuilder builder = v5Builder(NOTES_EP + "/route", routeId);
        if (page != null) {
            builder.setParameter("page", String.valueOf(page));
        }
        if (perPage != null) {
            builder.setParameter("per_page", String.valueOf(perPage));
        }
        return this.makeRequest(RequestMethod.GET, builder, (HttpEntity) null, RouteNoteCollection.class);
    }

    /**
     * Lists the notes of a route destination, one page at a time: {@code GET
     * https://wh.route4me.com/modules/api/v5.0/notes/destination/{routeDestinationId}}.
     * Every {@code null} page argument is left out of the query.
     *
     * @param routeDestinationId the route destination ID
     * @param page the page number, from 1 ({@code page})
     * @param perPage the number of items per page ({@code per_page})
     * @return the page of notes
     * @throws IllegalArgumentException if {@code routeDestinationId} is {@code null}, empty, {@code .} or {@code ..},
     *     or contains {@code /}, {@code \} or {@code ;}
     * @throws APIException if the request fails, the server answers with an error status or the answer cannot be parsed
     */
    public RouteNoteCollection getNotesByDestination(String routeDestinationId, Integer page, Integer perPage)
            throws APIException {
        URIBuilder builder = v5Builder(NOTES_EP + "/destination", routeDestinationId);
        if (page != null) {
            builder.setParameter("page", String.valueOf(page));
        }
        if (perPage != null) {
            builder.setParameter("per_page", String.valueOf(perPage));
        }
        return this.makeRequest(RequestMethod.GET, builder, (HttpEntity) null, RouteNoteCollection.class);
    }

    /**
     * Lists the custom note types: {@code GET https://wh.route4me.com/modules/api/v5.0/notes/custom-types}.
     *
     * @return the custom note types
     * @throws APIException if the request fails, the server answers with an error status or the answer cannot be parsed
     */
    public NoteCustomTypeCollection getNoteCustomTypes() throws APIException {
        return this.makeRequest(RequestMethod.GET, v5Builder(NOTES_CUSTOM_TYPES_EP), (HttpEntity) null,
                NoteCustomTypeCollection.class);
    }

    /**
     * Creates a custom note type: {@code POST https://wh.route4me.com/modules/api/v5.0/notes/custom-types}, with the
     * request as the JSON body.
     *
     * @param request the type and its values; the spec requires {@code note_custom_type} and
     *     {@code note_custom_type_values}
     * @return the custom note types
     * @throws IllegalArgumentException if {@code request} is {@code null} or has no type or no values
     * @throws APIException if the request fails, the server answers with an error status or the answer cannot be parsed
     */
    public NoteCustomTypeCollection createNoteCustomType(NoteCustomTypeStoreRequest request) throws APIException {
        if (request == null || isEmpty(request.getNoteCustomType()) || request.getNoteCustomTypeValues() == null
                || request.getNoteCustomTypeValues().isEmpty()) {
            throw new IllegalArgumentException("A custom note type needs note_custom_type and note_custom_type_values");
        }
        return this.makeRequest(RequestMethod.POST, v5Builder(NOTES_CUSTOM_TYPES_EP), this.gson.toJson(request),
                NoteCustomTypeCollection.class);
    }

    /**
     * Lists account custom note types: {@code GET https://wh.route4me.com/modules/api/v5.0/custom-note-type}.
     * This endpoint returns a plain array, while {@link #getNoteCustomTypes()} uses {@code /notes/custom-types}
     * and returns a collection with a {@code data} field.
     *
     * @return the custom note types, or an empty list when the response has no types or no content
     * @throws APIException if the request fails, the server answers with an error status or the answer cannot be parsed
     */
    public List<CustomNoteType> getAllCustomNoteTypes() throws APIException {
        CustomNoteType[] types = this.makeRequest(RequestMethod.GET, v5Builder(CUSTOM_NOTE_TYPES_EP),
                (HttpEntity) null, CustomNoteType[].class);
        return types == null ? Collections.emptyList() : new ArrayList<>(Arrays.asList(types));
    }

    /**
     * Adds an account custom note type: {@code POST https://wh.route4me.com/modules/api/v5.0/custom-note-type},
     * with {@code {"type": ..., "values": [...]}} as the JSON body. The shared model's
     * {@code note_custom_field_type} property is not part of this endpoint's contract and is not sent; the supplied
     * request is not changed.
     *
     * <p>This endpoint returns {@code result} and {@code affected}. For the {@code /notes/custom-types} endpoint
     * and its collection response, use {@link #createNoteCustomType(NoteCustomTypeStoreRequest)}.
     *
     * @param request the nonblank type name and at least one non-null value
     * @return the result and number of added types, or {@code null} if the server returns no content
     * @throws IllegalArgumentException if the request, type name or values are missing, or a value is {@code null};
     *     nothing is sent
     * @throws APIException if the request fails, the server answers with an error status or the answer cannot be parsed
     */
    public CustomNoteTypeResponse addCustomNoteType(CustomNoteTypeRequest request) throws APIException {
        if (request == null || request.getNoteCustomType() == null || request.getNoteCustomType().trim().isEmpty()) {
            throw new IllegalArgumentException("A custom note type needs a name (type)");
        }
        if (request.getNoteCustomTypeValues() == null || request.getNoteCustomTypeValues().isEmpty()) {
            throw new IllegalArgumentException("A custom note type needs at least one non-null value (values)");
        }
        for (String value : request.getNoteCustomTypeValues()) {
            if (value == null) {
                throw new IllegalArgumentException("A custom note type value must not be null");
            }
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("type", request.getNoteCustomType());
        body.put("values", request.getNoteCustomTypeValues());
        return this.makeJSONRequest(RequestMethod.POST, v5Builder(CUSTOM_NOTE_TYPES_EP), body,
                CustomNoteTypeResponse.class);
    }

    /**
     * Adds several notes: {@code POST https://wh.route4me.com/modules/api/v5.0/notes/bulk-create}, with the request as
     * the JSON body.
     *
     * @param request the notes; the spec requires at least one, each with {@code route_id} and
     *     {@code strNoteContents}
     * @return whether the notes were accepted, and whether a background job creates them
     * @throws IllegalArgumentException if {@code request} is {@code null}, has no notes or a note misses a required
     *     field
     * @throws APIException if the request fails, the server answers with an error status or the answer cannot be parsed
     */
    public BulkNotesResponse bulkCreateNotes(NoteStoreBulkRequest request) throws APIException {
        if (request == null || request.getNotes() == null || request.getNotes().isEmpty()) {
            throw new IllegalArgumentException("A bulk create needs at least one note");
        }
        for (int i = 0; i < request.getNotes().size(); i++) {
            requireNote(request.getNotes().get(i), "The note at index " + i);
        }
        return this.makeRequest(RequestMethod.POST, v5Builder(NOTES_BULK_CREATE_EP), this.gson.toJson(request),
                BulkNotesResponse.class);
    }

    /** Rejects a note without the fields the spec requires, before any request is sent. */
    private static void requireNote(NoteStoreRequest note, String what) {
        if (note == null || isEmpty(note.getRouteId()) || isEmpty(note.getNoteContents())) {
            throw new IllegalArgumentException(what + " needs route_id and strNoteContents");
        }
    }

    /** Tells whether a text is {@code null} or empty. */
    private static boolean isEmpty(String text) {
        return text == null || text.isEmpty();
    }
}
