package dev.lyricsky;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.text.OrderedText;
import net.minecraft.text.StringVisitable;

import java.util.List;

/** Zeichnet die aktuelle Zeile Wort fuer Wort gross oben im Bild. */
public class LyricsHud {
    public static void render(DrawContext ctx, RenderTickCounter tick) {
        LyricSkyConfig cfg = LyricSkyClient.config;
        if (!cfg.enabled) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) return;

        List<LyricLine> lines = LyricSkyClient.player.lyrics();
        if (lines.isEmpty()) return;
        long pos = LyricSkyClient.player.position();

        int idx = -1;
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).startMs() <= pos) idx = i; else break;
        }
        if (idx < 0) return;

        LyricLine cur = lines.get(idx);
        if (cur.text().isEmpty()) return;

        long start = cur.startMs();
        long end = idx + 1 < lines.size() ? lines.get(idx + 1).startMs() : start + 5000;
        String[] words = cur.text().split("\\s+");

        long usable = (long) (Math.max(600, end - start) * 0.8);
        usable = Math.min(usable, words.length * 700L);
        if (pos > start + usable + 2500) return; // in langen Pausen ausblenden

        int totalW = 0;
        for (String w : words) totalW += w.length() + 1;

        StringBuilder sb = new StringBuilder();
        int acc = 0;
        for (String w : words) {
            long wordStart = start + usable * acc / totalW;
            if (wordStart > pos) break;
            if (sb.length() > 0) sb.append(' ');
            sb.append(w);
            acc += w.length() + 1;
        }
        if (sb.length() == 0) return;

        TextRenderer tr = mc.textRenderer;
        float scale = cfg.scale;
        int sw = ctx.getScaledWindowWidth();
        int sh = ctx.getScaledWindowHeight();
        int maxW = (int) (sw * 0.8f / scale);
        List<OrderedText> wrapped = tr.wrapLines(StringVisitable.plain(sb.toString()), maxW);

        ctx.getMatrices().push();
        ctx.getMatrices().scale(scale, scale, 1f);
        int y = (int) (sh * cfg.yPercent / 100f / scale);
        for (OrderedText l : wrapped) {
            int x = (int) ((sw / scale - tr.getWidth(l)) / 2f);
            ctx.drawTextWithShadow(tr, l, x, y, 0xFFFFFFFF);
            y += tr.fontHeight + 2;
        }
        ctx.getMatrices().pop();
    }
}
