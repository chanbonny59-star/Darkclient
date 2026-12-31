package pl.darkclient;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class DarkClient implements ClientModInitializer {
    public static boolean autoTotem = true;
    public static boolean reach = false;
    public static boolean fly = false;
    public static boolean boatFly = false;
    public static double reachDistance = 5.0;
    public static double flySpeed = 0.6;
    public static double boatSpeed = 0.8;
    private static KeyBinding menuKey;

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
            if (client.player == null || client.world == null) return;
            if (autoTotem) AutoTotem.tick(client);
            if (fly && client.player.getAbilities().allowFlying == false) {
                client.player.getAbilities().allowFlying = true;
                client.player.getAbilities().flying = true;
                client.player.sendAbilitiesUpdate();
            } else if (!fly && client.player.getAbilities().allowFlying && !client.player.isCreative() && !client.player.isSpectator()) {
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
    }
}
