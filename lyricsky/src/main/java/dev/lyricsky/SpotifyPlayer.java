package dev.lyricsky;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/** Fragt Spotify alle 2 Sekunden und rechnet die Songposition dazwischen selbst weiter. */
public class SpotifyPlayer {
    public record Track(String id, String title, String artist, String album, long durationMs) {}

    private final SpotifyAuth auth;
    private final HttpClient http = HttpClient.newHttpClient();
    private volatile Track track;
    private volatile boolean playing;
    private volatile long basePos;
    private volatile long baseStamp;
    private volatile List<LyricLine> lyrics = List.of();
    private String lyricsFor = "";

    public SpotifyPlayer(SpotifyAuth auth) {
        this.auth = auth;
    }

    public void start() {
        ScheduledExecutorService ex = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "lyricsky-poll");
            t.setDaemon(true);
            return t;
        });
        ex.scheduleWithFixedDelay(() -> {
            try { poll(); } catch (Exception ignored) {}
        }, 2, 2, TimeUnit.SECONDS);
    }

    public List<LyricLine> lyrics() { return lyrics; }

    public long position() {
        long p = playing ? basePos + (System.currentTimeMillis() - baseStamp) : basePos;
        return p + LyricSkyClient.config.offsetMs;
    }

    private HttpResponse<String> get(String token) throws Exception {
        HttpRequest req = HttpRequest.newBuilder(URI.create("https://api.spotify.com/v1/me/player/currently-playing"))
                .header("Authorization", "Bearer " + token).GET().build();
        return http.send(req, HttpResponse.BodyHandlers.ofString());
    }

    private void poll() throws Exception {
        if (!LyricSkyClient.config.enabled || !auth.isLoggedIn()) return;

        long before = System.currentTimeMillis();
        HttpResponse<String> res = get(auth.getToken(false));
        if (res.statusCode() == 401) res = get(auth.getToken(true));
        long stamp = (before + System.currentTimeMillis()) / 2; // Latenz grob ausgleichen

        if (res.statusCode() == 204) { playing = false; return; }
        if (res.statusCode() != 200) return;

        JsonObject j = JsonParser.parseString(res.body()).getAsJsonObject();
        JsonElement itemEl = j.get("item");
        if (itemEl == null || itemEl.isJsonNull()) return; // Werbung / Podcast
        JsonObject item = itemEl.getAsJsonObject();
        if (item.has("type") && !"track".equals(item.get("type").getAsString())) return;

        String id = item.get("id").getAsString();
        basePos = j.get("progress_ms").getAsLong();
        baseStamp = stamp;
        playing = j.get("is_playing").getAsBoolean();

        if (!id.equals(lyricsFor)) {
            lyricsFor = id;
            lyrics = List.of();
            Track t = new Track(
                    id,
                    item.get("name").getAsString(),
                    item.getAsJsonArray("artists").get(0).getAsJsonObject().get("name").getAsString(),
                    item.getAsJsonObject("album").get("name").getAsString(),
                    item.get("duration_ms").getAsLong());
            track = t;
            lyrics = LyricsProvider.fetch(t);
            LyricSkyClient.chat(lyrics.isEmpty()
                    ? "Keine synchronisierten Lyrics gefunden fuer: " + t.title()
                    : "Lyrics geladen: " + t.artist() + " - " + t.title());
        }
    }
}
