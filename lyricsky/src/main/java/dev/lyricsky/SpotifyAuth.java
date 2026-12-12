package dev.lyricsky;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpServer;
import net.minecraft.util.Util;

import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/** Spotify-Login per PKCE (kein Client Secret noetig). */
public class SpotifyAuth {
    private static final String REDIRECT = "http://127.0.0.1:8888/callback";
    private final HttpClient http = HttpClient.newHttpClient();
    private volatile String accessToken = "";
    private volatile long expiresAtMs = 0;
    private HttpServer server;

    public boolean isLoggedIn() {
        return !LyricSkyClient.config.refreshToken.isEmpty();
    }

    public synchronized void login() {
        String clientId = LyricSkyClient.config.clientId;
        if (clientId.isEmpty()) {
            LyricSkyClient.chat("Erst /lyricsky clientid <ID> setzen.");
            return;
        }
        try {
            if (server != null) server.stop(0);

            byte[] rnd = new byte[48];
            new SecureRandom().nextBytes(rnd);
            String verifier = Base64.getUrlEncoder().withoutPadding().encodeToString(rnd);
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(verifier.getBytes(StandardCharsets.US_ASCII));
            String challenge = Base64.getUrlEncoder().withoutPadding().encodeToString(hash);

            HttpServer srv = HttpServer.create(new InetSocketAddress("127.0.0.1", 8888), 0);
            server = srv;
            srv.createContext("/callback", ex -> {
                String query = ex.getRequestURI().getRawQuery();
                String code = null;
                if (query != null) {
                    for (String p : query.split("&")) {
                        if (p.startsWith("code=")) code = URLDecoder.decode(p.substring(5), StandardCharsets.UTF_8);
                    }
                }
                byte[] body = "<html><body style='font-family:sans-serif'><h2>LyricSky verbunden. Du kannst dieses Fenster schliessen.</h2></body></html>"
                        .getBytes(StandardCharsets.UTF_8);
                ex.getResponseHeaders().add("Content-Type", "text/html; charset=utf-8");
                ex.sendResponseHeaders(200, body.length);
                try (OutputStream os = ex.getResponseBody()) { os.write(body); }
                final String c = code;
                new Thread(() -> {
                    srv.stop(0);
                    if (c == null) { LyricSkyClient.chat("Login fehlgeschlagen."); return; }
                    boolean ok = tokenRequest("grant_type=authorization_code&code=" + enc(c)
                            + "&redirect_uri=" + enc(REDIRECT) + "&client_id=" + enc(clientId)
                            + "&code_verifier=" + enc(verifier));
                    LyricSkyClient.chat(ok ? "Mit Spotify verbunden! Spiel einen Song ab." : "Token-Abruf fehlgeschlagen.");
                }).start();
            });
            srv.start();

            // nach 5 Minuten aufraeumen
            Thread t = new Thread(() -> {
                try { Thread.sleep(300_000); } catch (InterruptedException ignored) {}
                srv.stop(0);
            });
            t.setDaemon(true);
            t.start();

            String url = "https://accounts.spotify.com/authorize?client_id=" + enc(clientId)
                    + "&response_type=code&redirect_uri=" + enc(REDIRECT)
                    + "&code_challenge_method=S256&code_challenge=" + challenge
                    + "&scope=" + enc("user-read-currently-playing user-read-playback-state");
            Util.getOperatingSystem().open(URI.create(url));
            LyricSkyClient.chat("Browser geoeffnet. Bitte bei Spotify zustimmen.");
        } catch (Exception e) {
            LyricSkyClient.chat("Login-Fehler: " + e.getMessage() + " (Port 8888 belegt?)");
        }
    }

    public synchronized String getToken(boolean forceRefresh) {
        if (!isLoggedIn()) return "";
        if (forceRefresh || accessToken.isEmpty() || System.currentTimeMillis() > expiresAtMs) {
            tokenRequest("grant_type=refresh_token&refresh_token=" + enc(LyricSkyClient.config.refreshToken)
                    + "&client_id=" + enc(LyricSkyClient.config.clientId));
        }
        return accessToken;
    }

    private boolean tokenRequest(String form) {
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create("https://accounts.spotify.com/api/token"))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(form)).build();
            HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() != 200) return false;
            JsonObject j = JsonParser.parseString(res.body()).getAsJsonObject();
            accessToken = j.get("access_token").getAsString();
            expiresAtMs = System.currentTimeMillis() + j.get("expires_in").getAsLong() * 1000 - 30_000;
            if (j.has("refresh_token")) {
                LyricSkyClient.config.refreshToken = j.get("refresh_token").getAsString();
                LyricSkyClient.config.save();
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private static String enc(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }
}
