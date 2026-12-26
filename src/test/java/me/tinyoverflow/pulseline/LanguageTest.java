package me.tinyoverflow.pulseline;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import me.tinyoverflow.pulseline.bar.Look;
import me.tinyoverflow.pulseline.bar.Style;
import org.junit.jupiter.api.Test;

class LanguageTest {
    private static JsonObject read(String language) {
        try (var reader = new InputStreamReader(LanguageTest.class.getResourceAsStream("/assets/pulseline/lang/" + language + ".json"), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (IOException e) {
            throw new AssertionError(e);
        }
    }

    @Test void bothLanguagesHaveTheSameTexts() { assertEquals(read("en_us").keySet(), read("de_de").keySet()); }

    @Test void everyChoiceHasAText() {
        check("style", Style.values());
        check("death", Look.Death.values());
        check("fire", Look.Fire.values());
        check("effect", Look.Effect.values());
        check("tempo", Look.Tempo.values());
    }

    private static void check(String key, Enum<?>[] values) {
        for (var value : values) for (String end : new String[] {"", ".description"}) {
            String name = "pulseline.settings." + key + "." + value.name().toLowerCase(Locale.ROOT) + end;
            assertTrue(read("en_us").has(name), name);
        }
    }
}
