package dev.lyricsky;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.text.Text;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

public class Commands {
    public static void register(CommandDispatcher<FabricClientCommandSource> d, CommandRegistryAccess access) {
        d.register(literal("lyricsky")
            .then(literal("clientid").then(argument("id", StringArgumentType.word()).executes(c -> {
                LyricSkyClient.config.clientId = StringArgumentType.getString(c, "id");
                LyricSkyClient.config.save();
                c.getSource().sendFeedback(Text.literal("[LyricSky] Client-ID gespeichert. Jetzt /lyricsky login"));
                return 1;
            })))
            .then(literal("login").executes(c -> {
                new Thread(() -> LyricSkyClient.auth.login(), "lyricsky-login").start();
                return 1;
            }))
            .then(literal("logout").executes(c -> {
                LyricSkyClient.config.refreshToken = "";
                LyricSkyClient.config.save();
                c.getSource().sendFeedback(Text.literal("[LyricSky] Ausgeloggt."));
                return 1;
            }))
            .then(literal("toggle").executes(c -> {
                LyricSkyClient.config.enabled = !LyricSkyClient.config.enabled;
                LyricSkyClient.config.save();
                c.getSource().sendFeedback(Text.literal("[LyricSky] " + (LyricSkyClient.config.enabled ? "an" : "aus")));
                return 1;
            }))
            .then(literal("scale").then(argument("wert", FloatArgumentType.floatArg(0.5f, 8f)).executes(c -> {
                LyricSkyClient.config.scale = FloatArgumentType.getFloat(c, "wert");
                LyricSkyClient.config.save();
                return 1;
            })))
            .then(literal("y").then(argument("prozent", IntegerArgumentType.integer(0, 90)).executes(c -> {
                LyricSkyClient.config.yPercent = IntegerArgumentType.getInteger(c, "prozent");
                LyricSkyClient.config.save();
                return 1;
            })))
            .then(literal("offset").then(argument("ms", IntegerArgumentType.integer(-5000, 5000)).executes(c -> {
                LyricSkyClient.config.offsetMs = IntegerArgumentType.getInteger(c, "ms");
                LyricSkyClient.config.save();
                c.getSource().sendFeedback(Text.literal("[LyricSky] Offset: " + LyricSkyClient.config.offsetMs + " ms"));
                return 1;
            })))
        );
    }
}
