package de.hugoglow;

import de.hugoglow.mixin.BlockDisplayInvoker;
import de.hugoglow.mixin.DisplayInvoker;
import de.hugoglow.mixin.ItemDisplayInvoker;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.DisplayEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.AffineTransformation;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Rein clientseitige Effekte, nur du siehst sie. */
public class KillEffects {
    private static final Map<LivingEntity, Integer> attacked = new HashMap<>(); // Ziel -> Ticks übrig
    private static final List<Effect> effects = new ArrayList<>();
    private static ClientWorld lastWorld;
    private static int nextId = -1_000_000;

    private static class Effect {
        Vec3d pos;
        int age;
        final List<Entity> grave = new ArrayList<>();
        final List<Entity> skulls = new ArrayList<>();
    }

    public static void register() {
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient() && entity instanceof LivingEntity living
                    && (!Config.data.onlyPlayers || living instanceof PlayerEntity)) {
                attacked.put(living, 100);
            }
            return ActionResult.PASS;
        });
    }

    public static void tick(MinecraftClient client) {
        if (client.world != lastWorld) { // Weltwechsel
            lastWorld = client.world;
            attacked.clear();
            effects.clear();
        }
        if (client.world == null || client.player == null) return;

        attacked.entrySet().removeIf(e -> {
            LivingEntity target = e.getKey();
            if (target.isDead()) {
                spawn(client, new Vec3d(target.getX(), target.getY(), target.getZ()));
                return true;
            }
            e.setValue(e.getValue() - 1);
            return e.getValue() <= 0;
        });

        effects.removeIf(effect -> update(client.world, effect));
    }

    public static void spawn(MinecraftClient client, Vec3d pos) {
        ClientWorld world = client.world;
        if (world == null || client.player == null) return;
        Effect effect = new Effect();
        effect.pos = pos;
        if (Config.data.grave) {
            float s = Config.data.graveSize / 100f;
            // Grabstein zum Spieler drehen
            float yaw = (float) Math.atan2(client.player.getX() - pos.x, client.player.getZ() - pos.z);
            Quaternionf turn = new Quaternionf().rotationY(yaw);
            part(world, effect, turn, Blocks.COBBLESTONE.getDefaultState(), 0f, 1.0f * s, 0.15f * s, 0.55f * s);
            part(world, effect, turn, Blocks.STONE.getDefaultState(), 0.15f * s, 0.75f * s, 0.85f * s, 0.2f * s);
            part(world, effect, turn, Blocks.STONE.getDefaultState(), 1.0f * s, 0.5f * s, 0.18f * s, 0.2f * s);
        }
        if (Config.data.skulls) {
            for (int i = 0; i < Config.data.skullCount; i++) {
                DisplayEntity.ItemDisplayEntity skull =
                        new DisplayEntity.ItemDisplayEntity(EntityType.ITEM_DISPLAY, world);
                ((ItemDisplayInvoker) skull).hugoglow$setStack(new ItemStack(Items.SKELETON_SKULL));
                ((DisplayInvoker) skull).hugoglow$setBillboard(DisplayEntity.BillboardMode.CENTER);
                add(world, skull, pos.add(0, 0.5, 0));
                effect.skulls.add(skull);
            }
        }
        effects.add(effect);
    }

    private static void part(ClientWorld world, Effect effect, Quaternionf turn, BlockState state,
                             float y, float width, float height, float depth) {
        DisplayEntity.BlockDisplayEntity block =
                new DisplayEntity.BlockDisplayEntity(EntityType.BLOCK_DISPLAY, world);
        ((BlockDisplayInvoker) block).hugoglow$setState(state);
        Vector3f offset = new Vector3f(-width / 2, y, -depth / 2).rotate(turn);
        ((DisplayInvoker) block).hugoglow$setTransformation(new AffineTransformation(
                offset, new Quaternionf(turn), new Vector3f(width, height, depth), new Quaternionf()));
        add(world, block, effect.pos);
        effect.grave.add(block);
    }

    private static void add(ClientWorld world, Entity entity, Vec3d pos) {
        entity.setId(nextId--);
        entity.setPosition(pos.x, pos.y, pos.z);
        world.addEntity(entity);
    }

    private static void remove(ClientWorld world, List<Entity> list) {
        for (Entity e : list) world.removeEntity(e.getId(), Entity.RemovalReason.DISCARDED);
        list.clear();
    }

    private static boolean update(ClientWorld world, Effect effect) {
        effect.age++;
        Vec3d pos = effect.pos;
        // Shockwave: wachsender Ring aus farbigen Partikeln
        if (Config.data.wave && effect.age <= 14) {
            double radius = effect.age * 0.4;
            int points = (int) (radius * 16) + 8;
            DustParticleEffect dust = new DustParticleEffect(Config.data.waveColor, 1.4f);
            for (int i = 0; i < points; i++) {
                double a = Math.PI * 2 * i / points;
                world.addParticleClient(dust, pos.x + Math.cos(a) * radius, pos.y + 0.2,
                        pos.z + Math.sin(a) * radius, 0, 0, 0);
            }
        }
        // Totenköpfe: kreisen nach oben
        for (int i = 0; i < effect.skulls.size(); i++) {
            double a = Math.PI * 2 * i / effect.skulls.size() + effect.age * 0.15;
            double radius = 0.5 + effect.age * 0.03;
            effect.skulls.get(i).setPosition(pos.x + Math.cos(a) * radius,
                    pos.y + 0.5 + effect.age * 0.06, pos.z + Math.sin(a) * radius);
        }
        if (effect.age == 40) remove(world, effect.skulls);
        if (effect.age >= 100) {
            remove(world, effect.grave);
            return true;
        }
        return false;
    }
}
