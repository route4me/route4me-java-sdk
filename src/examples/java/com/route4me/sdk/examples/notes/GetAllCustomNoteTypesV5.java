package com.route4me.sdk.examples.notes;

import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.notes.CustomNoteType;
import com.route4me.sdk.services.notes.NotesManagerV5;
import java.io.IOException;
import java.util.List;

/**
 * Lists account custom note types through the V5 custom-note-type endpoint with
 * {@link NotesManagerV5#getAllCustomNoteTypes}. Set {@code R4M_API_KEY} to your API key.
 */
public class GetAllCustomNoteTypesV5 {
    public static void main(String[] args) {
        String apiKey = System.getenv("R4M_API_KEY");
        if (apiKey == null || apiKey.isEmpty()) {
            System.err.println("Set R4M_API_KEY to your Route4Me API key.");
            return;
        }
        try (NotesManagerV5 manager = new NotesManagerV5(apiKey)) {
            List<CustomNoteType> types = manager.getAllCustomNoteTypes();
            if (types.isEmpty()) {
                System.out.println("No custom note types were returned.");
            }
            for (CustomNoteType type : types) {
                System.out.println(type.getNoteCustomTypeId() + " " + type.getNoteCustomType() + ": "
                        + type.getNoteCustomTypeValues());
            }
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }
}
