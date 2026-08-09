package io.github.sp1r1n.testrail.models;

import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Reads an {@link Envelope} from either a paginated object or a bare JSON array.
 *
 * <p>One deserializer covers every list endpoint; the differences are just the wrapper class
 * and the key its array hides under.
 *
 * @param <E> envelope type
 * @param <T> element type
 */
public final class EnvelopeDeserializer<E extends Envelope<T>, T> implements JsonDeserializer<E> {

    private final Supplier<E> factory;
    private final Class<T> itemType;
    private final String arrayKey;

    /**
     * @param factory  creates an empty envelope
     * @param itemType element type, deserialized through the surrounding Gson instance
     * @param arrayKey key holding the array in the paginated form, for example {@code cases}
     */
    public EnvelopeDeserializer(Supplier<E> factory, Class<T> itemType, String arrayKey) {
        this.factory = factory;
        this.itemType = itemType;
        this.arrayKey = arrayKey;
    }

    @Override
    public E deserialize(JsonElement json, Type type, JsonDeserializationContext context) {
        E envelope = factory.get();
        JsonArray array;

        if (json.isJsonArray()) {
            array = json.getAsJsonArray();
        } else if (json.isJsonObject()) {
            JsonObject object = json.getAsJsonObject();
            JsonElement entries = object.get(arrayKey);
            if (entries == null || entries.isJsonNull() || !entries.isJsonArray()) {
                throw new JsonParseException(
                        "Expected a '" + arrayKey + "' array in the TestRail response but got: " + object);
            }
            array = entries.getAsJsonArray();
            envelope.offset = optionalInt(object, "offset");
            envelope.limit = optionalInt(object, "limit");
            envelope.size = optionalInt(object, "size");
        } else {
            throw new JsonParseException(
                    "Expected an array or a paginated object for '" + arrayKey + "' but got: " + json);
        }

        List<T> items = new ArrayList<>(array.size());
        for (JsonElement element : array) {
            items.add(context.deserialize(element, itemType));
        }
        envelope.items = items;
        return envelope;
    }

    private static Integer optionalInt(JsonObject object, String key) {
        JsonElement element = object.get(key);
        return element == null || element.isJsonNull() ? null : element.getAsInt();
    }
}
