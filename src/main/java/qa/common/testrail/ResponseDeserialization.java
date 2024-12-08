package qa.common.testrail;

import com.google.gson.*;
import com.google.gson.reflect.TypeToken;
import qa.common.testrail.models.Result;

import java.lang.reflect.Type;
import java.util.List;

public class ResponseDeserialization implements JsonDeserializer<List<Result>> {

    @Override
    public List<Result> deserialize(JsonElement json, Type type, JsonDeserializationContext context) throws JsonParseException {
        JsonArray array = new JsonArray();
        array.addAll(json.getAsJsonObject().get("results").getAsJsonArray());

        Type listType = new TypeToken<List<Result>>() {
        }.getType();
        return new Gson().fromJson(array, listType);
    }
}
