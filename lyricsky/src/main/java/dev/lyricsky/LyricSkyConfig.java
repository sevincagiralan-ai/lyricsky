package dev.lyricsky;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

public class LyricSkyConfig {
    public String clientId = "";
    public String refreshToken = "";
    public boolean enabled = true;
    public float scale = 3.0f;
    public int yPercent = 18;
    public long offsetMs = 0;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("lyricsky.json");

    public static LyricSkyConfig load() {
        try {
            if (Files.exists(PATH)) {
                LyricSkyConfig c = GSON.fromJson(Files.readString(PATH), LyricSkyConfig.class);
                if (c != null) return c;
            }
        } catch (Exception ignored) {}
        LyricSkyConfig c = new LyricSkyConfig();
        c.save();
        return c;
    }

    public synchronized void save() {
        try {
            Files.writeString(PATH, GSON.toJson(this));
        } catch (Exception ignored) {}
    }
}
