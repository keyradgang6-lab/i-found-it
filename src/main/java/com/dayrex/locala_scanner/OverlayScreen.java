package com.dayrex.locala_scanner;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public final class OverlayScreen extends Screen {
    private TextFieldWidget queryField;
    private int selectedModule = -1;
    private boolean waitingForKey;
    private String notice = "Local-world tools | Right Shift closes";
    private int scroll;

    public OverlayScreen() { super(Text.literal("Local AI Scanner")); }

    @Override
    protected void init() {
        int left = width / 2 - 218;
        queryField = new TextFieldWidget(textRenderer, left + 14, 86, 390, 20, Text.literal("Search"));
        queryField.setMaxLength(80);
        queryField.setPlaceholder(Text.literal("find chest / furnace / crafting_table ..."));
        addDrawableChild(queryField);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        renderBackground(ctx, mouseX, mouseY, delta);
        int panelW = 420, panelH = Math.min(height - 34, 390);
        int left = width / 2 - panelW - 8;
        int top = (height - panelH) / 2;
        int right = width / 2 + 8;
        ctx.fill(left, top, left + panelW, top + panelH, 0xE91A1E2B);
        ctx.fill(right, top, right + panelW, top + panelH, 0xE91A1E2B);
        ctx.fill(left, top, left + panelW, top + 34, 0xFF29364D);
        ctx.fill(right, top, right + panelW, top + 34, 0xFF29364D);
        ctx.drawText(textRenderer, "AI  /  LOCAL SCANNER", left + 14, top + 12, 0xFFFFFFFF, false);
        ctx.drawText(textRenderer, "MODULES  /  FEATURES", right + 14, top + 12, 0xFFFFFFFF, false);

        ctx.drawText(textRenderer, "Ask or search the loaded local world", left + 14, top + 48, 0xFFB8C7DD, false);
        queryField.setY(top + 72);
        queryField.render(ctx, mouseX, mouseY, delta);
        button(ctx, left + 14, top + 100, 112, 22, "SEARCH", 0xFF356C9E);
        button(ctx, left + 134, top + 100, 112, 22, "CANCEL", 0xFF8A4148);
        ctx.drawTextWrapped(textRenderer, Text.literal(LocalAiScannerClient.SEARCH.status()),
                left + 14, top + 132, panelW - 28, 0xFFE0E8F5);
        ctx.drawText(textRenderer, "Matches (max 256 shown):", left + 14, top + 190, 0xFFFF7777, false);
        int y = top + 207;
        for (int i = Math.max(0, scroll); i < Math.min(LocalAiScannerClient.SEARCH.hits().size(), scroll + 7); i++) {
            SearchEngine.Hit hit = LocalAiScannerClient.SEARCH.hits().get(i);
            ctx.drawText(textRenderer, hit.id() + "  @  " + hit.pos().getX() + ", " +
                    hit.pos().getY() + ", " + hit.pos().getZ(), left + 14, y, 0xFFFF7777, false);
            y += 17;
        }
        ctx.drawText(textRenderer, "Search scope: up to 1000 nearby chunk positions.", left + 14,
                top + panelH - 36, 0xFF9EABC0, false);
        ctx.drawText(textRenderer, "Only already-loaded chunks are inspected.", left + 14,
                top + panelH - 22, 0xFF9EABC0, false);

        ModuleManager mm = LocalAiScannerClient.MODULES;
        int my = top + 48;
        for (int i = 0; i < mm.all().size(); i++) {
            ModuleManager.Module m = mm.get(i);
            ctx.fill(right + 12, my - 5, right + panelW - 12, my + 48, 0xFF242F42);
            ctx.drawText(textRenderer, m.name, right + 22, my + 1, 0xFFFFFFFF, false);
            ctx.drawText(textRenderer, m.description, right + 22, my + 15, 0xFF9EABC0, false);
            button(ctx, right + 22, my + 29, 72, 18, m.enabled ? "ON" : "OFF",
                    m.enabled ? 0xFF287B5B : 0xFF515D70);
            button(ctx, right + 102, my + 29, 84, 18, "SETTINGS", 0xFF405C85);
            if (selectedModule == i) {
                ctx.drawText(textRenderer, "Mode: " + m.mode + "  |  Key: " +
                        (m.keyCode < 0 ? "None" : keyName(m.keyCode)), right + 202, my + 33, 0xFFFFD27A, false);
            }
            my += 59;
        }
        if (selectedModule >= 0) {
            ModuleManager.Module m = mm.get(selectedModule);
            ctx.drawText(textRenderer, "Selected: " + m.name, right + 18, top + panelH - 74, 0xFFFFD27A, false);
            ctx.drawText(textRenderer, "Mode: click Weak / Normal / Strong below", right + 18,
                    top + panelH - 58, 0xFFB8C7DD, false);
            button(ctx, right + 18, top + panelH - 36, 70, 20, "WEAK", 0xFF405C85);
            button(ctx, right + 94, top + panelH - 36, 76, 20, "NORMAL", 0xFF405C85);
            button(ctx, right + 176, top + panelH - 36, 76, 20, "STRONG", 0xFF405C85);
            button(ctx, right + 260, top + panelH - 36, 112, 20,
                    waitingForKey ? "PRESS KEY..." : "SET KEY", 0xFF805F35);
        }
        ctx.drawText(textRenderer, notice, left + 14, top + panelH + 8, 0xFFB8C7DD, false);
        super.render(ctx, mouseX, mouseY, delta);
    }

    private void button(DrawContext ctx, int x, int y, int w, int h, String label, int color) {
        ctx.fill(x, y, x + w, y + h, color);
        ctx.drawCenteredTextWithShadow(textRenderer, label, x + w / 2, y + (h - 8) / 2, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int panelW = 420, panelH = Math.min(height - 34, 390);
        int left = width / 2 - panelW - 8, right = width / 2 + 8, top = (height - panelH) / 2;
        if (button == 0 && mx >= left + 14 && mx <= left + 126 && my >= top + 100 && my <= top + 122) {
            LocalAiScannerClient.SEARCH.start(queryField.getText(), client);
            notice = "Search started.";
            return true;
        }
        if (button == 0 && mx >= left + 134 && mx <= left + 246 && my >= top + 100 && my <= top + 122) {
            LocalAiScannerClient.SEARCH.cancel();
            notice = "Search stopped.";
            return true;
        }
        int myRow = top + 48;
        for (int i = 0; i < LocalAiScannerClient.MODULES.all().size(); i++) {
            if (my >= myRow + 24 && my <= myRow + 47) {
                if (mx >= right + 22 && mx <= right + 94) {
                    ModuleManager.Module m = LocalAiScannerClient.MODULES.get(i);
                    m.enabled = !m.enabled;
                    notice = m.name + (m.enabled ? " enabled." : " disabled.");
                    return true;
                }
                if (mx >= right + 102 && mx <= right + 186) {
                    selectedModule = i;
                    return true;
                }
            }
            myRow += 59;
        }
        if (selectedModule >= 0 && my >= top + panelH - 36 && my <= top + panelH - 16) {
            ModuleManager.Module m = LocalAiScannerClient.MODULES.get(selectedModule);
            if (mx >= right + 18 && mx <= right + 88) m.mode = ModuleManager.Mode.WEAK;
            else if (mx >= right + 94 && mx <= right + 170) m.mode = ModuleManager.Mode.NORMAL;
            else if (mx >= right + 176 && mx <= right + 252) m.mode = ModuleManager.Mode.STRONG;
            else if (mx >= right + 260 && mx <= right + 372) {
                waitingForKey = true;
                notice = "Press a key to assign this module. ESC cancels.";
            }
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (waitingForKey && selectedModule >= 0) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                waitingForKey = false;
                notice = "Key assignment cancelled.";
            } else {
                LocalAiScannerClient.MODULES.get(selectedModule).keyCode = keyCode;
                waitingForKey = false;
                notice = "Key assigned: " + keyName(keyCode);
            }
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private String keyName(int key) {
        String s = GLFW.glfwGetKeyName(key, 0);
        return s == null ? "Key " + key : s.toUpperCase();
    }

    @Override public boolean shouldPause() { return false; }
}
