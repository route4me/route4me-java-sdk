package com.route4me.sdk.examples.notes;

import com.route4me.sdk.examples.utils.ExampleInput;
import com.route4me.sdk.exception.APIException;
import com.route4me.sdk.services.notes.CustomNoteTypeRequest;
import com.route4me.sdk.services.notes.CustomNoteTypeResponse;
import com.route4me.sdk.services.notes.NotesManagerV5;
import java.io.IOException;
import java.util.List;

/**
 * Adds an account custom note type with {@link NotesManagerV5#addCustomNoteType}. Set {@code R4M_API_KEY},
 * {@code CUSTOM_NOTE_TYPE} to a new type name, and {@code CUSTOM_NOTE_VALUES} to its comma-separated values.
 * Use a test account: the example creates a custom note type in that account.
 */
public class AddCustomNoteTypeV5 {
    public static void main(String[] args) {
        String name = System.getenv("CUSTOM_NOTE_TYPE");
        if (name == null || name.trim().isEmpty()) {
            System.err.println("Set CUSTOM_NOTE_TYPE to the name of the custom note type to create.");
            return;
        }
        List<String> values = ExampleInput.toList("CUSTOM_NOTE_VALUES", System.getenv("CUSTOM_NOTE_VALUES"));
        if (values == null) {
            return;
        }
        if (values.isEmpty()) {
            System.err.println("Set CUSTOM_NOTE_VALUES to the comma-separated values of the new type.");
            return;
        }
        String apiKey = System.getenv("R4M_API_KEY");
        if (apiKey == null || apiKey.isEmpty()) {
            System.err.println("Set R4M_API_KEY to your Route4Me API key.");
            return;
        }
        CustomNoteTypeRequest request = new CustomNoteTypeRequest();
        request.setNoteCustomType(name.trim());
        request.setNoteCustomTypeValues(values);
        try (NotesManagerV5 manager = new NotesManagerV5(apiKey)) {
            CustomNoteTypeResponse response = manager.addCustomNoteType(request);
            if (response == null) {
                System.out.println("The request completed without a response body.");
                return;
            }
            System.out.println(response.getResult() + ", affected: " + response.getAffected());
        } catch (APIException | IOException e) {
            e.printStackTrace();
        }
    }
}
