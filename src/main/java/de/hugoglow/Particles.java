package de.hugoglow;

import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.particle.TintedParticleEffect;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class Particles {
    public static final String INVIS = "floopy:invis";

    /** Größe in Prozent, 0 = aus. */
    public static int size(ParticleEffect effect) {
        // Unsichtbarkeit nutzt den Effekt-Partikel mit der Farbe 0xF6F6F6
        if (effect.getType() == ParticleTypes.ENTITY_EFFECT && effect instanceof TintedParticleEffect t
                && near(t.getRed()) && near(t.getGreen()) && near(t.getBlue())
                && Config.data.particles.containsKey(INVIS)) {
            return Config.data.particles.get(INVIS);
        }
        Identifier id = Registries.PARTICLE_TYPE.getId(effect.getType());
        return id == null ? 100 : Config.data.particles.getOrDefault(id.toString(), 100);
    }

    private static boolean near(float value) {
        return Math.abs(value - 0xF6 / 255f) < 0.01f;
    }

    public static String label(String id) {
        return id.equals(INVIS) ? "Invis Partikel" : id.replace("minecraft:", "").replace('_', ' ');
    }

    public static List<String> search(String text) {
        String wanted = text.trim().toLowerCase(Locale.ROOT);
        List<String> ids = new ArrayList<>();
        for (Identifier id : Registries.PARTICLE_TYPE.getIds()) ids.add(id.toString());
        ids.sort(null);
        ids.add(0, INVIS);
        ids.removeIf(id -> !label(id).contains(wanted));
        return ids;
    }
}
