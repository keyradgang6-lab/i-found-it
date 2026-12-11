package com.dayrex.locala_scanner;

import net.minecraft.client.MinecraftClient;
import java.util.*;
import net.minecraft.client.util.InputUtil;

public final class ModuleManager {
    public enum Mode { WEAK, NORMAL, STRONG }

    public static final class Module {
        public final String name;
        public final String description;
        public boolean enabled;
        public Mode mode = Mode.NORMAL;
        public int keyCode = -1;
        Module(String name, String description, boolean enabled) {
            this.name = name; this.description = description; this.enabled = enabled;
        }
    }

    private final List<Module> modules = new ArrayList<>();
    private final Map<Integer, Boolean> keyWasDown = new HashMap<>();
    public ModuleManager() {
        modules.add(new Module("Target Highlighter", "Red outline for locally discovered blocks", true));
        modules.add(new Module("Base / Activity Finder", "Searches signs and common containers", false));
        modules.add(new Module("Movement HUD", "Displays local movement information", false));
        modules.add(new Module("Combat Test", "Local target-range indicator only; no attacks", false));
    }
    public List<Module> all() { return Collections.unmodifiableList(modules); }
    public Module get(int index) { return modules.get(index); }
    public void tick(MinecraftClient client) {
        if (client.player == null || client.getWindow() == null) return;
        for (Module m : modules) {
            if (m.keyCode < 0) continue;
            boolean down = InputUtil.isKeyPressed(client.getWindow().getHandle(), m.keyCode);
            boolean wasDown = keyWasDown.getOrDefault(m.keyCode, false);
            if (down && !wasDown) m.enabled = !m.enabled;
            keyWasDown.put(m.keyCode, down);
        }
    }
}
