package de.hugoglow;

import de.hugoglow.mixin.OverlayAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;

public class HitColor {
    private static final int VANILLA = 0xB2FF0000;
    private static int applied = VANILLA;

    public static void tick(MinecraftClient client) {
        int wanted = VANILLA;
        if (Config.data.hit) {
            // Alpha = wie viel vom normalen Skin sichtbar bleibt
            int alpha = 255 - Config.data.hitStrength * 255 / 100;
            wanted = alpha << 24 | Config.data.hitColor;
        }
        if (wanted == applied || client.gameRenderer == null) return;
        NativeImageBackedTexture texture =
                ((OverlayAccessor) client.gameRenderer.getOverlayTexture()).floopy$getTexture();
        NativeImage image = texture.getImage();
        if (image == null) return;
        for (int y = 0; y < 8; y++)
            for (int x = 0; x < 16; x++) image.setColorArgb(x, y, wanted);
        texture.upload();
        applied = wanted;
    }
}
