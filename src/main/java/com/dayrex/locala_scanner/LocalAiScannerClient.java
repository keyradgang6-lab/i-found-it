package com.dayrex.locala_scanner;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public final class LocalAiScannerClient implements ClientModInitializer {
    public static final String MOD_ID = "local_ai_scanner";
    public static KeyBinding OPEN_MENU;
    public static final SearchEngine SEARCH = new SearchEngine();
    public static final ModuleManager MODULES = new ModuleManager();

    @Override
    public void onInitializeClient() {
        OPEN_MENU = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.local_ai_scanner.open_menu",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                "category.local_ai_scanner"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (OPEN_MENU.wasPressed()) {
                if (client.currentScreen instanceof OverlayScreen) {
                    client.setScreen(null);
                } else if (client.currentScreen == null) {
                    client.setScreen(new OverlayScreen());
                }
            }
            SEARCH.tick(client);
            MODULES.tick(client);
        });
    }

    public static MinecraftClient client() {
        return MinecraftClient.getInstance();
    }
}
