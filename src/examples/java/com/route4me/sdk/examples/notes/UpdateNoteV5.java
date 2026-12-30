package com.route4me.sdk.examples.notes;

import com.route4me.sdk.examples.utils.ExampleInput;
import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.notes.NoteUpdateRequest;
import com.route4me.sdk.services.notes.NotesManagerV5;
import com.route4me.sdk.services.notes.RouteNoteResource;
import java.io.IOException;

/**
 * Changes a note through the V5 API with {@link NotesManagerV5#updateNote}. Set {@code NOTE_ID} to the numeric ID
 * of a note of a test account and {@code NOTE_CONTENTS} to its new text. Omitting {@code strUpdateType} resets
 * the activity type, so the example reads the note first and preserves its activity and device types.
 */
public class UpdateNoteV5 {
    public static void main(String[] args) {
        Long noteId = ExampleInput.toLong("NOTE_ID", System.getenv("NOTE_ID"));
        if (noteId == null) {
            return;
        }
        String contents = System.getenv("NOTE_CONTENTS");
        if (contents == null || contents.trim().isEmpty()) {
            System.err.println("Set NOTE_CONTENTS to the new text of the note.");
            return;
        }
        String apiKey = System.getenv("R4M_API_KEY");
        try (NotesManagerV5 manager = new NotesManagerV5(apiKey)) {
            RouteNoteResource note = replaceContents(manager, noteId, contents);
            if (note == null) {
                System.out.println("The update returned no note.");
                return;
            }
            System.out.println("Updated note " + note.getNoteId());
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }

    static RouteNoteResource replaceContents(NotesManagerV5 manager, Long noteId, String contents)
            throws APIException {
        RouteNoteResource current = manager.getNote(noteId.toString());
        if (current == null || !noteId.equals(current.getNoteId())) {
            throw new APIException("The requested note was missing from the response. No update was sent.");
        }
        NoteUpdateRequest request = new NoteUpdateRequest();
        request.setNoteContents(contents);
        request.setDeviceType(current.getDeviceType());
        String activity = current.getActivityType();
        if (activity != null && !activity.trim().isEmpty()) {
            request.setUpdateType(activity);
        }
        return manager.updateNote(noteId.toString(), request);
    }
}
