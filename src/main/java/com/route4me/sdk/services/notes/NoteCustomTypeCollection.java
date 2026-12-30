package com.route4me.sdk.services.notes;

import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.annotations.JsonAdapter;
import com.google.gson.annotations.SerializedName;
import java.lang.reflect.Type;
import java.util.List;
import lombok.Data;

/** Custom note types from the list and create endpoints. */
@Data
public class NoteCustomTypeCollection {
    /** The created type in a one-element list, or the list of types. */
    @SerializedName("data")
    @JsonAdapter(TypesAdapter.class)
    private List<NoteCustomType> data;

    /** Normalize the single object returned by creation while keeping the list API. */
    static final class TypesAdapter implements JsonDeserializer<List<NoteCustomType>> {
        @Override
        public List<NoteCustomType> deserialize(JsonElement value, Type type, JsonDeserializationContext context)
                throws JsonParseException {
            if (value.isJsonObject()) {
                JsonArray types = new JsonArray();
                types.add(value);
                return context.deserialize(types, type);
            }
            return context.deserialize(value, type);
        }
    }
}
