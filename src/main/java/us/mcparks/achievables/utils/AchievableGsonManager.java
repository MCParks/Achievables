package us.mcparks.achievables.utils;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.common.collect.Multimap;
import com.google.common.collect.SetMultimap;
import com.google.common.collect.Multimaps;
import com.google.common.collect.Sets;
import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializer;
import lombok.Getter;
import us.mcparks.achievables.triggers.AchievableTrigger;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

public class AchievableGsonManager {
    private static GsonBuilder defaultGsonBuilder = new GsonBuilder().registerTypeAdapter(Multimap.class,
                    (JsonSerializer<Multimap>) (multimap, type, jsonSerializationContext) -> jsonSerializationContext.serialize(multimap.asMap()))
            .registerTypeAdapter(Multimap.class,
                    (JsonDeserializer<Multimap>) (jsonElement, type, jsonDeserializationContext) -> {
                        final SetMultimap<AchievableTrigger.Type, String> map = Multimaps.newSetMultimap(new HashMap<>(),
                                () -> Sets.newHashSet());
                        for (Map.Entry<String, JsonElement> entry : ((JsonObject) jsonElement).entrySet()) {
                            for (JsonElement element : (JsonArray) entry.getValue()) {
                                map.get(new AchievableTrigger.Type(entry.getKey()))
                                        .add(element.getAsString());
                            }
                        }
                        return map;
                    })
            // Whole numbers in state come back as Integer if they fit, else Long; others as Double.
            // Scripts' in/contains/indexOf use equals, and Integer.equals(Long) is false, so reloaded
            // state must have the types scripts produce in a session (see CanonicalNumbers).
            .setObjectToNumberStrategy(CanonicalNumbers.GSON_STRATEGY);

    @Getter
    private static Gson gson = defaultGsonBuilder.create();

    public static void transformGson(Consumer<GsonBuilder> transformer) {
        transformer.accept(defaultGsonBuilder);
        gson = defaultGsonBuilder.create();
    }
}
