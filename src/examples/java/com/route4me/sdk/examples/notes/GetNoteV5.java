package com.route4me.sdk.examples.notes;

import com.route4me.sdk.examples.utils.ExampleInput;
import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.notes.NotesManagerV5;
import com.route4me.sdk.services.notes.RouteNoteResource;
import java.io.IOException;

/**
 * Reads one note through the V5 API with {@link NotesManagerV5#getNote}. Set {@code NOTE_ID} to its numeric ID.
 */
public class GetNoteV5 {
    public static void main(String[] args) {
        Long noteId = ExampleInput.toLong("NOTE_ID", System.getenv("NOTE_ID"));
        if (noteId == null) {
            return;
        }
        String apiKey = System.getenv("R4M_API_KEY");
        try (NotesManagerV5 manager = new NotesManagerV5(apiKey)) {
            RouteNoteResource note = manager.getNote(noteId.toString());
            if (note == null) {
                System.out.println("The response contains no note.");
                return;
            }
            System.out.println("Note ID: " + note.getNoteId());
            System.out.println("Contents: " + note.getContents());
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }
}
