package pl.darkclient;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class DarkClient implements ClientModInitializer {
    public static boolean autoTotem = true;
    public static boolean reach = false;
    public static boolean fly = false;
    public static boolean boatFly = false;
    public static boolean autoSprint = false;
    public static boolean zoom = false;
    public static boolean coordinatesHud = false;
    public static double reachDistance = 5.0;
    public static double flySpeed = 0.6;
    public static double boatSpeed = 0.8;
    private static KeyBinding menuKey;
    private static boolean zoomApplied = false;
    private static int previousFov = 70;

    @Override public void onInitializeClient() {
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.darkclient.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_U,
            "category.darkclient"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (menuKey.wasPressed()) {
                if (client.currentScreen instanceof DarkMenuScreen) client.setScreen(null);
                else client.setScreen(new DarkMenuScreen());
            }
            if (client.player == null || client.world == null) {
                if (zoomApplied) {
                    client.options.getFov().setValue(previousFov);
                    zoomApplied = false;
                }
                return;
            }

            if (autoTotem) AutoTotem.tick(client);

            if (autoSprint && client.options.forwardKey.isPressed()
                    && !client.options.sneakKey.isPressed()
                    && !client.player.isUsingItem()) {
                client.player.setSprinting(true);
            }

            if (zoom && !zoomApplied) {
                previousFov = client.options.getFov().getValue();
                zoomApplied = true;
            }
            if (zoomApplied) {
                if (zoom) client.options.getFov().setValue(30);
                else {
                    client.options.getFov().setValue(previousFov);
                    zoomApplied = false;
                }
            }

            if (fly) {
                client.player.getAbilities().setFlySpeed((float) flySpeed);
                if (!client.player.getAbilities().allowFlying) {
                    client.player.getAbilities().allowFlying = true;
                    client.player.getAbilities().flying = true;
                    client.player.sendAbilitiesUpdate();
                }
            } else if (client.player.getAbilities().allowFlying
                    && !client.player.isCreative() && !client.player.isSpectator()) {
                client.player.getAbilities().allowFlying = false;
                client.player.getAbilities().flying = false;
                client.player.sendAbilitiesUpdate();
            }

            if (boatFly && client.player.getVehicle() != null) {
                var vehicle = client.player.getVehicle();
                double y = 0;
                if (client.options.jumpKey.isPressed()) y = boatSpeed;
                if (client.options.sneakKey.isPressed()) y = -boatSpeed;
                vehicle.setVelocity(vehicle.getVelocity().x, y, vehicle.getVelocity().z);
            }
        });

        HudRenderCallback.EVENT.register((drawContext, tickCounter) -> {
            var client = net.minecraft.client.MinecraftClient.getInstance();
            if (coordinatesHud && client.player != null) {
                var p = client.player.getPos();
                String coords = String.format("XYZ  %.1f  %.1f  %.1f", p.x, p.y, p.z);
                drawContext.drawText(client.textRenderer, Text.literal(coords), 8, 8, 0xFFFFFFFF, true);
            }
        });
    }
}
