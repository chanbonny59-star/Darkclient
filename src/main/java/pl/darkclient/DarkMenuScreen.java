package pl.darkclient;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class DarkMenuScreen extends Screen {
    private static final int PANEL_W = 344;
    private static final int PANEL_H = 226;

    public DarkMenuScreen() { super(Text.literal("DarkClient")); }

    @Override protected void init() {
        int left = width / 2 - 158;
        int top = height / 2 - 72;
        int right = left + 166;
        int row = 29;

        addDrawableChild(toggle("Auto Totem", () -> DarkClient.autoTotem, v -> DarkClient.autoTotem = v, left, top));
        addDrawableChild(toggle("Auto Sprint", () -> DarkClient.autoSprint, v -> DarkClient.autoSprint = v, right, top));
        addDrawableChild(toggle("Reach", () -> DarkClient.reach, v -> DarkClient.reach = v, left, top + row));
        addDrawableChild(valueButton("Reach range", () -> DarkClient.reachDistance, 3.0, 8.0, 0.5,
            v -> DarkClient.reachDistance = v, right, top + row));
        addDrawableChild(toggle("Fly", () -> DarkClient.fly, v -> DarkClient.fly = v, left, top + row * 2));
        addDrawableChild(valueButton("Fly speed", () -> DarkClient.flySpeed, 0.2, 1.5, 0.1,
            v -> DarkClient.flySpeed = v, right, top + row * 2));
        addDrawableChild(toggle("Boat Fly", () -> DarkClient.boatFly, v -> DarkClient.boatFly = v, left, top + row * 3));
        addDrawableChild(valueButton("Boat speed", () -> DarkClient.boatSpeed, 0.2, 1.5, 0.1,
            v -> DarkClient.boatSpeed = v, right, top + row * 3));
        addDrawableChild(toggle("Zoom", () -> DarkClient.zoom, v -> DarkClient.zoom = v, left, top + row * 4));
        addDrawableChild(toggle("Coordinates HUD", () -> DarkClient.coordinatesHud, v -> DarkClient.coordinatesHud = v, right, top + row * 4));
    }

    private ButtonWidget toggle(String name, java.util.function.BooleanSupplier get,
                                java.util.function.Consumer<Boolean> set, int x, int y) {
        return ButtonWidget.builder(label(name, get.getAsBoolean()), b -> {
            boolean next = !get.getAsBoolean();
            set.accept(next);
            b.setMessage(label(name, next));
        }).dimensions(x, y, 154, 22).build();
    }

    private ButtonWidget valueButton(String name, java.util.function.DoubleSupplier get,
                                     double min, double max, double step,
                                     java.util.function.DoubleConsumer set, int x, int y) {
        return ButtonWidget.builder(valueLabel(name, get.getAsDouble()), b -> {
            double next = get.getAsDouble() + step;
            if (next > max + 0.0001) next = min;
            set.accept(next);
            b.setMessage(valueLabel(name, next));
        }).dimensions(x, y, 154, 22).build();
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
        context.fill(x, y, x + PANEL_W, y + PANEL_H, 0xF0121420);
        context.fill(x, y, x + PANEL_W, y + 2, 0xFF8B5CF6);
        context.drawText(textRenderer, "DARKCLIENT", x + 16, y + 13, 0xFFF4F1FF, false);
        context.drawText(textRenderer, "CLIENT MODULES  /  U TO CLOSE", x + 16, y + 29, 0xFF9295A5, false);
        context.fill(x + 16, y + 45, x + PANEL_W - 16, y + 46, 0xFF303342);
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, "Fabric 1.21.4", width / 2, y + PANEL_H - 15, 0xFF9295A5);
    }

    @Override public boolean shouldPause() { return false; }
}
