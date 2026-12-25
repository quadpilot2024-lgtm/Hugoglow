package de.hugoglow;

import de.hugoglow.mixin.CameraAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

public class Glow {
    /** Farbe, wenn der Spieler leuchten soll, sonst null. */
    public static Integer colorFor(Entity entity) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!Config.data.glow || mc.world == null || mc.player == null || entity == mc.player) return null;
        if (!(entity instanceof AbstractClientPlayerEntity p)) return null;
        Integer color = Config.data.players.get(Config.key(p.getGameProfile().name()));
        if (color == null || p.isInvisible() || !fullyVisible(mc, p)) return null;
        return color;
    }

    // Der Outline-Effekt wird durch Wände gezeichnet. Darum nur aktivieren,
    // wenn ALLE Prüfpunkte der Hitbox von der Kamera aus frei sichtbar sind.
    private static boolean fullyVisible(MinecraftClient mc, Entity target) {
        Vec3d eye = ((CameraAccessor) mc.gameRenderer.getCamera()).hugoglow$getPos();
        Box box = target.getBoundingBox();
        for (int x = 0; x <= 2; x++)
            for (int y = 0; y <= 4; y++)
                for (int z = 0; z <= 2; z++) {
                    Vec3d point = new Vec3d(
                            box.minX + (box.maxX - box.minX) * x / 2.0,
                            box.minY + 0.05 + (box.maxY - box.minY - 0.1) * y / 4.0,
                            box.minZ + (box.maxZ - box.minZ) * z / 2.0);
                    HitResult hit = mc.world.raycast(new RaycastContext(eye, point,
                            RaycastContext.ShapeType.VISUAL, RaycastContext.FluidHandling.NONE, mc.player));
                    if (hit.getType() != HitResult.Type.MISS) return false;
                }
        return true;
    }
}
