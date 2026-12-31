package pl.darkclient;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class DarkMenuScreen extends Screen {
    private static final int PANEL_W = 430;
    private static final int PANEL_H = 350;

    public DarkMenuScreen() { super(Text.literal("DarkClient")); }

    @Override protected void init() {
        int left = width / 2 - 199;
        int right = left + 204;
        int top = height / 2 - 155;
        int row = 25;

        addDrawableChild(toggle("Auto Totem", () -> DarkClient.autoTotem, v -> DarkClient.autoTotem = v, left, top));
        addDrawableChild(toggle("KillAura", () -> DarkClient.killAura, v -> DarkClient.killAura = v, right, top));
        addDrawableChild(toggle("Aim Assist", () -> DarkClient.aimAssist, v -> DarkClient.aimAssist = v, left, top + row));
        addDrawableChild(toggle("Auto Clicker", () -> DarkClient.autoClicker, v -> DarkClient.autoClicker = v, right, top + row));
        addDrawableChild(toggle("Trigger Bot", () -> DarkClient.triggerBot, v -> DarkClient.triggerBot = v, left, top + row * 2));
        addDrawableChild(valueButton("Aura range", () -> DarkClient.auraRange, 2.0, 6.0, 0.5,
            v -> DarkClient.auraRange = v, right, top + row * 2));
        addDrawableChild(toggle("Reach", () -> DarkClient.reach, v -> DarkClient.reach = v, left, top + row * 3));
        addDrawableChild(toggle("Speed", () -> DarkClient.speed, v -> DarkClient.speed = v, right, top + row * 3));
        addDrawableChild(toggle("NoFall", () -> DarkClient.noFall, v -> DarkClient.noFall = v, left, top + row * 4));
        addDrawableChild(valueButton("Speed multiplier", () -> DarkClient.speedMultiplier, 1.1, 2.0, 0.1,
            v -> DarkClient.speedMultiplier = v, right, top + row * 4));
        addDrawableChild(toggle("Fly", () -> DarkClient.fly, v -> DarkClient.fly = v, left, top + row * 5));
        addDrawableChild(toggle("Boat Fly", () -> DarkClient.boatFly, v -> DarkClient.boatFly = v, right, top + row * 5));
        addDrawableChild(toggle("Auto Sprint", () -> DarkClient.autoSprint, v -> DarkClient.autoSprint = v, left, top + row * 6));
        addDrawableChild(toggle("Fullbright", () -> DarkClient.fullbright, v -> DarkClient.fullbright = v, right, top + row * 6));
        addDrawableChild(toggle("Zoom", () -> DarkClient.zoom, v -> DarkClient.zoom = v, left, top + row * 7));
        addDrawableChild(toggle("Coordinates HUD", () -> DarkClient.coordinatesHud, v -> DarkClient.coordinatesHud = v, right, top + row * 7));
        addDrawableChild(toggle("Market AutoBuy", () -> DarkClient.marketAutoBuy,
            v -> DarkClient.marketAutoBuy = v, left, top + row * 8));
        addDrawableChild(valueButton("Market max $", () -> DarkClient.marketMaxPrice, 100, 100000, 100,
            v -> DarkClient.marketMaxPrice = (long) v, right, top + row * 8));
        addDrawableChild(filterButton(left, top + row * 9));
    }

    private ButtonWidget filterButton(int x, int y) {
        String[] filters = {"bell", "diamond", "netherite", "totem", "elytra", "any"};
        return ButtonWidget.builder(Text.literal("Market item: " + DarkClient.marketItemFilter), b -> {
            int index = 0;
            for (int i = 0; i < filters.length; i++) if (filters[i].equals(DarkClient.marketItemFilter)) index = i;
            DarkClient.marketItemFilter = filters[(index + 1) % filters.length];
            b.setMessage(Text.literal("Market item: " + DarkClient.marketItemFilter));
        }).dimensions(x, y, 194, 20).build();
    }

    private ButtonWidget toggle(String name, java.util.function.BooleanSupplier get,
                                java.util.function.Consumer<Boolean> set, int x, int y) {
        return ButtonWidget.builder(label(name, get.getAsBoolean()), b -> {
            boolean next = !get.getAsBoolean();
            set.accept(next);
            b.setMessage(label(name, next));
        }).dimensions(x, y, 194, 20).build();
    }

    private ButtonWidget valueButton(String name, java.util.function.DoubleSupplier get,
                                     double min, double max, double step,
                                     java.util.function.DoubleConsumer set, int x, int y) {
        return ButtonWidget.builder(valueLabel(name, get.getAsDouble()), b -> {
            double next = get.getAsDouble() + step;
            if (next > max + 0.0001) next = min;
            set.accept(next);
            b.setMessage(valueLabel(name, next));
        }).dimensions(x, y, 194, 20).build();
    }

    private Text label(String name, boolean on) {
        return Text.literal(name + "   " + (on ? "ON" : "OFF"));
    }

    private Text valueLabel(String name, double value) {
        return Text.literal(name + "   " + String.format("%.1f", value));
    }

    @Override public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        int x = width / 2 - PANEL_W / 2;
        int y = height / 2 - PANEL_H / 2;
        context.fill(x, y, x + PANEL_W, y + PANEL_H, 0xF010111A);
        context.fill(x, y, x + PANEL_W, y + 3, 0xFF985BFF);
        context.drawText(textRenderer, "DARKCLIENT", x + 17, y + 13, 0xFFF7F2FF, false);
        context.drawText(textRenderer, "COMBAT  /  MOVEMENT  /  PLAYER  /  VISUALS  /  MARKET", x + 17, y + 29, 0xFF9B96AA, false);
        context.fill(x + 16, y + 43, x + PANEL_W - 16, y + 44, 0xFF34303F);
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, "U  CLOSE     •     FABRIC 1.21.4", width / 2, y + PANEL_H - 15, 0xFFAAA2B8);
    }

    @Override public boolean shouldPause() { return false; }
}
