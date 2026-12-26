package de.hugoglow;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

/** Runder Regler mit gefülltem Balken. */
public abstract class FlatSlider extends SliderWidget {
    protected FlatSlider(int x, int y, int w, double value) {
        super(x, y, w, 20, Text.empty(), value);
    }

    @Override
    public void renderWidget(DrawContext ctx, int mouseX, int mouseY, float delta) {
        int accent = MenuScreen.accent();
        int x = getX(), y = getY();
        MenuScreen.round(ctx, x, y, x + width, y + height, 6, isHovered() ? accent : 0xFF4A4560);
        MenuScreen.round(ctx, x + 1, y + 1, x + width - 1, y + height - 1, 5, 0xFF1A1724);
        int knob = x + 2 + (int) (value * (width - 8));
        ctx.fill(x + 3, y + 15, x + width - 3, y + 17, 0xFF3A3550);
        ctx.fill(x + 3, y + 15, knob + 2, y + 17, accent);
        MenuScreen.round(ctx, knob, y + 12, knob + 5, y + 20, 2, 0xFFFFFFFF);
        ctx.drawCenteredTextWithShadow(MinecraftClient.getInstance().textRenderer, getMessage(),
                x + width / 2, y + 3, 0xFFFFFFFF);
    }
}
