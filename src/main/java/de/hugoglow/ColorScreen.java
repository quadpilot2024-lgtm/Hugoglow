package de.hugoglow;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import java.util.Locale;
import java.util.function.IntConsumer;

/** Farbpalette: Farbfeld, Farbton-Leiste, Vorlagen und Hex-Eingabe. */
public class ColorScreen extends Screen {
    private static final int W = 270, H = 210, SIZE = 120;
    private static final int[] PRESETS = {
            0xFF0000, 0xFF8000, 0xFFFF00, 0x80FF00, 0x00FF00, 0x00FF80, 0x00FFFF, 0x0080FF,
            0x0000FF, 0x8000FF, 0xFF00FF, 0xFF0080, 0xFFFFFF, 0xAAAAAA, 0x555555, 0x000000};

    private final Screen parent;
    private final IntConsumer onDone;
    private float hue, sat, val;
    private int left, top, dragging; // 1 = Farbfeld, 2 = Farbton
    private TextFieldWidget hex;
    private boolean updating;

    public ColorScreen(Screen parent, int color, IntConsumer onDone) {
        super(Text.literal("Farbe wählen"));
        this.parent = parent;
        this.onDone = onDone;
        fromRgb(color);
    }

    private void fromRgb(int rgb) {
        float r = (rgb >> 16 & 255) / 255f, g = (rgb >> 8 & 255) / 255f, b = (rgb & 255) / 255f;
        float max = Math.max(r, Math.max(g, b)), d = max - Math.min(r, Math.min(g, b));
        val = max;
        sat = max == 0 ? 0 : d / max;
        if (d == 0) return;
        float h = max == r ? (g - b) / d : max == g ? 2 + (b - r) / d : 4 + (r - g) / d;
        hue = (h / 6 + 1) % 1;
    }

    private int rgb() {
        return MathHelper.hsvToRgb(Math.min(hue, 0.999f), sat, val) & 0xFFFFFF;
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        hex = new TextFieldWidget(textRenderer, left + 156, top + 52, 100, 18, Text.literal("Hex"));
        hex.setMaxLength(7);
        showHex();
        hex.setChangedListener(text -> {
            String s = text.replace("#", "");
            if (!updating && s.matches("[0-9a-fA-F]{6}")) fromRgb(Integer.parseInt(s, 16));
        });
        addDrawableChild(hex);
        addDrawableChild(new FlatButton(left + 14, top + H - 28, 116, 20, Text.literal("§aFertig"), () -> {
            onDone.accept(rgb());
            Config.save();
            client.setScreen(parent);
        }));
        addDrawableChild(new FlatButton(left + 140, top + H - 28, 116, 20, Text.literal("Abbrechen"), this::close));
    }

    private void showHex() {
        updating = true;
        hex.setText(String.format(Locale.ROOT, "#%06X", rgb()));
        updating = false;
    }

    private void pick(double x, double y) {
        if (dragging == 1) {
            sat = MathHelper.clamp((float) (x - left - 14) / SIZE, 0, 1);
            val = 1 - MathHelper.clamp((float) (y - top - 28) / SIZE, 0, 1);
        } else {
            hue = MathHelper.clamp((float) (y - top - 28) / SIZE, 0, 1);
        }
        showHex();
    }

    private static boolean inside(double x, double y, int bx, int by, int w, int h) {
        return x >= bx && x < bx + w && y >= by && y < by + h;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double x = click.x(), y = click.y();
        dragging = inside(x, y, left + 14, top + 28, SIZE, SIZE) ? 1
                : inside(x, y, left + 138, top + 28, 12, SIZE) ? 2 : 0;
        if (dragging != 0) {
            pick(x, y);
            return true;
        }
        for (int i = 0; i < PRESETS.length; i++) {
            if (inside(x, y, left + 156 + i % 4 * 25, top + 76 + i / 4 * 18, 22, 15)) {
                fromRgb(PRESETS[i]);
                showHex();
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double deltaX, double deltaY) {
        if (dragging == 0) return super.mouseDragged(click, deltaX, deltaY);
        pick(click.x(), click.y());
        return true;
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.renderBackground(ctx, mouseX, mouseY, delta);
        MenuScreen.round(ctx, left - 2, top - 2, left + W + 2, top + H + 2, 10, 0xFF8B5CF6);
        MenuScreen.round(ctx, left, top, left + W, top + H, 8, 0xFF121019);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(textRenderer, "§lFarbpalette", left + W / 2, top + 10, 0xFFFFFFFF);
        for (int x = 0; x < SIZE; x += 4)
            for (int y = 0; y < SIZE; y += 4)
                ctx.fill(left + 14 + x, top + 28 + y, left + 18 + x, top + 32 + y,
                        0xFF000000 | MathHelper.hsvToRgb(Math.min(hue, 0.999f),
                                x / (SIZE - 4f), 1 - y / (SIZE - 4f)));
        for (int y = 0; y < SIZE; y += 2)
            ctx.fill(left + 138, top + 28 + y, left + 150, top + 30 + y,
                    0xFF000000 | MathHelper.hsvToRgb(y / (float) SIZE, 1, 1));
        int cx = left + 14 + (int) (sat * (SIZE - 1)), cy = top + 28 + (int) ((1 - val) * (SIZE - 1));
        ctx.fill(cx - 3, cy - 3, cx + 3, cy + 3, 0xFFFFFFFF);
        ctx.fill(cx - 2, cy - 2, cx + 2, cy + 2, 0xFF000000 | rgb());
        int hy = top + 28 + (int) (hue * (SIZE - 1));
        ctx.fill(left + 136, hy - 1, left + 152, hy + 1, 0xFFFFFFFF);
        ctx.fill(left + 156, top + 28, left + 256, top + 48, 0xFF000000 | rgb());
        for (int i = 0; i < PRESETS.length; i++) {
            int px = left + 156 + i % 4 * 25, py = top + 76 + i / 4 * 18;
            ctx.fill(px, py, px + 22, py + 15, 0xFF000000 | PRESETS[i]);
        }
    }

    @Override
    public void close() {
        client.setScreen(parent);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
