package dev.lyricsky;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

public class LyricSkyClient implements ClientModInitializer {
    public static LyricSkyConfig config;
    public static SpotifyAuth auth;
    public static SpotifyPlayer player;

    @Override
    public void onInitializeClient() {
        config = LyricSkyConfig.load();
        auth = new SpotifyAuth();
        player = new SpotifyPlayer(auth);
        player.start();
        HudRenderCallback.EVENT.register(LyricsHud::render);
        ClientCommandRegistrationCallback.EVENT.register(Commands::register);
    }

    /** Thread-sichere Chat-Nachricht an den Spieler. */
    public static void chat(String msg) {
        MinecraftClient mc = MinecraftClient.getInstance();
        mc.execute(() -> {
            if (mc.player != null) mc.player.sendMessage(Text.literal("[LyricSky] " + msg), false);
        });
    }
}
