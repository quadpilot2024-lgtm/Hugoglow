package de.hugoglow;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.text.Text;

/** Runder, flacher Knopf in der Farbe des Designs. */
public class FlatButton extends ClickableWidget {
    private final Runnable action;
    public boolean selected;

    public FlatButton(int x, int y, int w, int h, Text text, Runnable action) {
        super(x, y, w, h, text);
        this.action = action;
    }

    @Override
    public void onClick(Click click, boolean doubled) {
        action.run();
    }

    @Override
    protected void renderWidget(DrawContext ctx, int mouseX, int mouseY, float delta) {
        int accent = MenuScreen.accent();
        boolean hover = active && isHovered();
        int fill = selected ? accent : hover ? 0xFF3A3550 : 0xFF24202F;
        MenuScreen.round(ctx, getX(), getY(), getX() + width, getY() + height, 6,
                hover || selected ? accent : 0xFF4A4560);
        MenuScreen.round(ctx, getX() + 1, getY() + 1, getX() + width - 1, getY() + height - 1, 5, fill);
        ctx.drawCenteredTextWithShadow(MinecraftClient.getInstance().textRenderer, getMessage(),
                getX() + width / 2, getY() + (height - 8) / 2, active ? 0xFFFFFFFF : 0xFF777777);
    }

    @Override
    protected void appendClickableNarrations(NarrationMessageBuilder builder) {
        appendDefaultNarrations(builder);
    }
}
