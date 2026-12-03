package com.route4me.sdk.examples.notes;

import com.route4me.sdk.examples.utils.ExampleInput;
import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.notes.DeleteNoteResponse;
import com.route4me.sdk.services.notes.NotesManagerV5;
import java.io.IOException;

/**
 * Deletes a note through the V5 API with {@link NotesManagerV5#deleteNote}. Set {@code NOTE_ID} to the numeric ID
 * of a note of a test account; the example deletes that note.
 */
public class DeleteNoteV5 {
    public static void main(String[] args) {
        Long noteId = ExampleInput.toLong("NOTE_ID", System.getenv("NOTE_ID"));
        if (noteId == null) {
            return;
        }
        String apiKey = System.getenv("R4M_API_KEY");
        try (NotesManagerV5 manager = new NotesManagerV5(apiKey)) {
            DeleteNoteResponse result = manager.deleteNote(noteId.toString());
            if (result == null) {
                System.out.println("The delete request completed without a response body.");
                return;
            }
            System.out.println("Delete status: " + result.getStatus());
            System.out.println("Note ID: " + result.getNoteId());
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }
}
