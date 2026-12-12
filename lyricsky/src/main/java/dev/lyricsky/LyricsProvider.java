package dev.lyricsky;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Holt zeitlich synchronisierte Lyrics (LRC-Format) von lrclib.net. */
public class LyricsProvider {
    private static final HttpClient HTTP = HttpClient.newHttpClient();
    private static final Pattern TS = Pattern.compile("\\[(\\d+):(\\d+(?:\\.\\d+)?)]");

    public static List<LyricLine> fetch(SpotifyPlayer.Track t) {
        try {
            String exact = "https://lrclib.net/api/get?track_name=" + enc(t.title())
                    + "&artist_name=" + enc(t.artist()) + "&album_name=" + enc(t.album())
                    + "&duration=" + (t.durationMs() / 1000);
            HttpResponse<String> r = send(exact);
            if (r.statusCode() == 200) {
                String s = synced(JsonParser.parseString(r.body()).getAsJsonObject());
                if (s != null) return parse(s);
            }
            r = send("https://lrclib.net/api/search?track_name=" + enc(t.title()) + "&artist_name=" + enc(t.artist()));
            if (r.statusCode() == 200) {
                JsonArray arr = JsonParser.parseString(r.body()).getAsJsonArray();
                for (JsonElement e : arr) {
                    String s = synced(e.getAsJsonObject());
                    if (s != null) return parse(s);
                }
            }
        } catch (Exception ignored) {}
        return List.of();
    }

    private static HttpResponse<String> send(String url) throws Exception {
        HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                .header("User-Agent", "LyricSky/1.0 (Minecraft Fabric mod)").GET().build();
        return HTTP.send(req, HttpResponse.BodyHandlers.ofString());
    }

    private static String synced(JsonObject o) {
        JsonElement e = o.get("syncedLyrics");
        return (e != null && !e.isJsonNull()) ? e.getAsString() : null;
    }

    static List<LyricLine> parse(String lrc) {
        List<LyricLine> out = new ArrayList<>();
        for (String line : lrc.split("\\R")) {
            Matcher m = TS.matcher(line);
            List<Long> times = new ArrayList<>();
            int end = 0;
            while (m.find() && m.start() == end) {
                times.add((long) (Integer.parseInt(m.group(1)) * 60000 + Double.parseDouble(m.group(2)) * 1000));
                end = m.end();
            }
            if (times.isEmpty()) continue;
            String text = line.substring(end).trim();
            for (long ts : times) out.add(new LyricLine(ts, text));
        }
        out.sort(Comparator.comparingLong(LyricLine::startMs));
        return out;
    }

    private static String enc(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }
}
