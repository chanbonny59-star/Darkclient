package pl.darkclient;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class DarkMenuScreen extends Screen {
    public DarkMenuScreen() { super(Text.literal("DarkClient")); }
    @Override protected void init() {
        int x = width / 2 - 100, y = height / 2 - 92;
        addDrawableChild(toggle("AutoTotem", () -> DarkClient.autoTotem, v -> DarkClient.autoTotem = v, x, y));
        addDrawableChild(toggle("Reach", () -> DarkClient.reach, v -> DarkClient.reach = v, x, y + 28));
        addDrawableChild(ButtonWidget.builder(Text.literal("Reach distance: " + String.format("%.1f", DarkClient.reachDistance)),
            b -> { DarkClient.reachDistance = DarkClient.reachDistance >= 6.0 ? 3.0 : DarkClient.reachDistance + 0.5; b.setMessage(Text.literal("Reach distance: " + String.format("%.1f", DarkClient.reachDistance))); }).dimensions(x, y + 56, 200, 20).build());
        addDrawableChild(toggle("Fly", () -> DarkClient.fly, v -> DarkClient.fly = v, x, y + 84));
        addDrawableChild(ButtonWidget.builder(Text.literal("Fly speed: " + String.format("%.1f", DarkClient.flySpeed)),
            b -> { DarkClient.flySpeed = DarkClient.flySpeed >= 1.5 ? 0.2 : DarkClient.flySpeed + 0.1; b.setMessage(Text.literal("Fly speed: " + String.format("%.1f", DarkClient.flySpeed))); }).dimensions(x, y + 112, 200, 20).build());
        addDrawableChild(toggle("BoatFly", () -> DarkClient.boatFly, v -> DarkClient.boatFly = v, x, y + 140));
        addDrawableChild(ButtonWidget.builder(Text.literal("Boat speed: " + String.format("%.1f", DarkClient.boatSpeed)),
            b -> { DarkClient.boatSpeed = DarkClient.boatSpeed >= 1.5 ? 0.2 : DarkClient.boatSpeed + 0.1; b.setMessage(Text.literal("Boat speed: " + String.format("%.1f", DarkClient.boatSpeed))); }).dimensions(x, y + 168, 200, 20).build());
    }
    private ButtonWidget toggle(String name, java.util.function.BooleanSupplier get, java.util.function.Consumer<Boolean> set, int x, int y) {
        return ButtonWidget.builder(label(name, get.getAsBoolean()), b -> {
            boolean next = !get.getAsBoolean(); set.accept(next); b.setMessage(label(name, next));
        }).dimensions(x, y, 200, 20).build();
    }
    private Text label(String name, boolean on) { return Text.literal(name + ": " + (on ? "ON" : "OFF")); }
    @Override public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, "DARKCLIENT", width / 2, height / 2 - 119, 0xFF8A5CFF);
        super.render(context, mouseX, mouseY, delta);
    }
    @Override public boolean shouldPause() { return false; }
}
