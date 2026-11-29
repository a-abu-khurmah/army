package de.flugzeugmod.client.police;

import de.flugzeugmod.network.WantedPayload;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.text.Text;

/**
 * Fahndungsanzeige oben rechts: 6 eigene Pixel-Sterne (gold = aktiv, blinkend = du wirst gesehen,
 * grau = Polizei sucht dich) plus ein Balken, wie weit du sie schon abgehängt hast.
 */
public final class WantedHud {
    public static int level;
    public static boolean seen;
    public static float escape;
    private static int lastLevel;
    private static long flashUntil;

    private static final int MARGIN = 6;
    /** Höhe der Anzeige – so weit rückt die Waffenanzeige des Stadt-HUDs nach unten. */
    public static final int HEIGHT = 16;

    // 9x9 Stern
    private static final String[] STAR = {
            "....#....",
            "....#....",
            "...###...",
            "#########",
            ".#######.",
            "..#####..",
            "..##.##..",
            ".##...##.",
            ".#.....#."};

    private WantedHud() {
    }

    public static void receive(WantedPayload p) {
        if (p.level() > lastLevel) flashUntil = System.currentTimeMillis() + 2500;
        lastLevel = p.level();
        level = p.level();
        seen = p.seen();
        escape = p.escape();
    }

    public static void reset() {
        level = 0;
        lastLevel = 0;
        seen = false;
        escape = 0;
    }

    public static boolean shown() {
        return level > 0 || System.currentTimeMillis() < flashUntil;
    }

    public static void render(DrawContext ctx, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (player == null || client.options.hudHidden || !shown()) return;

        int size = 9, gap = 2;
        int width = 6 * size + 5 * gap;
        int right = ctx.getScaledWindowWidth() - MARGIN;
        int y = player.getStatusEffects().isEmpty() ? MARGIN : MARGIN + 52;
        int x0 = right - width;
        long ms = System.currentTimeMillis();
        boolean blink = (ms / 250) % 2 == 0;
        boolean flashing = ms < flashUntil;

        ctx.fill(x0 - 3, y - 2, right + 2, y + size + 5, 0x66000000);
        for (int i = 0; i < 6; i++) {
            int x = x0 + i * (size + gap);
            boolean on = i < level;
            int color;
            if (!on) color = 0x55FFFFFF;
            else if (flashing && blink) color = 0xFFFFFFFF;
            else if (seen) color = blink ? 0xFFFFC21A : 0xFFE05A20;
            else color = 0xFFB8B8B8; // gesucht, aber nicht gesehen
            drawStar(ctx, x, y, on ? 0xFF000000 : 0x33000000, 1);
            drawStar(ctx, x, y, color, 0);
        }
        // Abhäng-Balken
        if (level > 0) {
            int barY = y + size + 2;
            ctx.fill(x0, barY, right, barY + 2, 0xFF202020);
            if (!seen) ctx.fill(x0, barY, x0 + Math.round(width * escape), barY + 2, 0xFF60C0FF);
            else ctx.fill(x0, barY, right, barY + 2, blink ? 0xFFD02020 : 0xFF2040D0);
            if (!seen && escape > 0f) {
                Text t = Text.translatable("hud.flugzeugmod.wanted_searching");
                int tw = client.textRenderer.getWidth(t);
                ctx.getMatrices().pushMatrix();
                ctx.getMatrices().translate(right - tw * 0.6f, barY + 4);
                ctx.getMatrices().scale(0.6f, 0.6f);
                ctx.drawText(client.textRenderer, t, 0, 0, 0xFFBBDDFF, true);
                ctx.getMatrices().popMatrix();
            }
        }
    }

    private static void drawStar(DrawContext ctx, int x, int y, int color, int offset) {
        for (int r = 0; r < STAR.length; r++) {
            String row = STAR[r];
            int c = 0;
            while (c < row.length()) {
                if (row.charAt(c) != '#') {
                    c++;
                    continue;
                }
                int start = c;
                while (c < row.length() && row.charAt(c) == '#') c++;
                ctx.fill(x + start + offset, y + r + offset, x + c + offset, y + r + 1 + offset, color);
            }
        }
    }
}
