package de.hugoglow;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class HugoGlow implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Config.load();
        KillEffects.register();
        KeyBinding key = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.hugoglow.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K,
                KeyBinding.Category.create(Identifier.of("hugoglow", "main"))));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            KillEffects.tick(client);
            HitColor.tick(client);
            while (key.wasPressed()) {
                if (client.currentScreen == null) client.setScreen(new MenuScreen());
            }
        });
    }
}
