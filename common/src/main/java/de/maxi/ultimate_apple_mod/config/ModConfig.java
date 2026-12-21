package de.maxi.ultimate_apple_mod.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import de.maxi.ultimate_apple_mod.ultimate_apple_mod;
import me.shedaniel.architectury.platform.Platform;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Loads and saves the settings in {@link ModOption} as
 * {@code config/ultimate_apple_mod.json}.
 */
public final class ModConfig {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static Path file() {
        return Platform.getConfigFolder().resolve(ultimate_apple_mod.MOD_ID + ".json");
    }

    /** Reads the file. Missing or unreadable values keep their default. */
    public static void load() {
        Path file = file();
        if (Files.exists(file)) {
            try {
                JsonObject json = GSON.fromJson(new String(Files.readAllBytes(file), StandardCharsets.UTF_8), JsonObject.class);
                for (ModOption option : ModOption.values()) {
                    option.reset();
                    if (json != null) read(option, json.get(option.key));
                }
            } catch (IOException | RuntimeException e) {
                // Leave a broken file alone so the player can repair it
                System.err.println("[" + ultimate_apple_mod.MOD_ID + "] Cannot read " + file + ": " + e);
                return;
            }
        }
        save(); // creates the file and adds settings that are new in this version
    }

    private static void read(ModOption option, JsonElement element) {
        if (element == null || !element.isJsonPrimitive()) return;
        JsonPrimitive value = element.getAsJsonPrimitive();
        if (option.isSwitch && value.isBoolean()) option.set(value.getAsBoolean() ? 1 : 0);
        if (!option.isSwitch && value.isNumber()) option.set(value.getAsInt());
    }

    public static void save() {
        JsonObject json = new JsonObject();
        for (ModOption option : ModOption.values()) {
            if (option.isSwitch) json.addProperty(option.key, option.isOn());
            else                 json.addProperty(option.key, option.get());
        }
        try {
            Files.createDirectories(file().getParent());
            Files.write(file(), (GSON.toJson(json) + "\n").getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            System.err.println("[" + ultimate_apple_mod.MOD_ID + "] Cannot save " + file() + ": " + e);
        }
    }

    private ModConfig() {}
}
