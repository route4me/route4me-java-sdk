package com.route4me.sdk.services.routing;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import com.google.gson.TypeAdapter;
import com.google.gson.TypeAdapterFactory;
import com.google.gson.reflect.TypeToken;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.google.gson.stream.JsonWriter;
import java.io.IOException;
import java.nio.CharBuffer;
import java.util.ArrayList;
import java.util.List;

/** Reads an encoded polyline or the usual coordinate array for a V4 route path. */
final class RoutePathAdapterFactory implements TypeAdapterFactory {
    private static final TypeToken<List<GeoCoordinates>> POINTS = new TypeToken<List<GeoCoordinates>>() { };

    @Override
    public <T> TypeAdapter<T> create(Gson gson, TypeToken<T> type) {
        if (!POINTS.equals(type)) {
            return null;
        }
        TypeAdapter<T> coordinates = gson.getAdapter(type);
        return new TypeAdapter<T>() {
            @Override
            public void write(JsonWriter out, T value) throws IOException {
                coordinates.write(out, value);
            }

            @Override
            @SuppressWarnings("unchecked") // The type token above is exactly List<GeoCoordinates>.
            public T read(JsonReader in) throws IOException {
                if (in.peek() == JsonToken.STRING) {
                    return (T) decode(in.nextString());
                }
                return coordinates.read(in);
            }
        };
    }

    private static List<GeoCoordinates> decode(String polyline) {
        CharBuffer input = CharBuffer.wrap(polyline);
        List<GeoCoordinates> points = new ArrayList<>();
        long latitude = 0;
        long longitude = 0;
        while (input.hasRemaining()) {
            latitude += readDelta(input);
            longitude += readDelta(input);
            GeoCoordinates point = new GeoCoordinates();
            point.setLatitude(latitude / 100000.0);
            point.setLongitude(longitude / 100000.0);
            points.add(point);
        }
        return points;
    }

    /** Reads one signed coordinate delta from its little-endian, five-bit groups. */
    private static long readDelta(CharBuffer input) {
        long value = 0;
        for (int shift = 0; shift <= 30 && input.hasRemaining(); shift += 5) {
            int group = input.get() - 63;
            if (group < 0 || group > 63 || (shift == 30 && group > 3)) {
                throw new JsonSyntaxException("Invalid encoded route path");
            }
            value |= (long) (group & 31) << shift;
            if (group < 32) {
                long magnitude = value >>> 1;
                return (value & 1) == 0 ? magnitude : ~magnitude;
            }
        }
        throw new JsonSyntaxException("Incomplete encoded route path");
    }
}
