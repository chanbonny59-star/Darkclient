package pl.darkclient;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

public class DarkClient implements ClientModInitializer {
    public static boolean autoTotem = true, reach = false, fly = false, boatFly = false;
    public static boolean autoSprint = false, zoom = false, coordinatesHud = false;
    public static boolean killAura = false, aimAssist = false, autoClicker = false, triggerBot = false;
    public static boolean speed = false, noFall = false, fullbright = false;
    public static boolean marketAutoBuy = false;
    public static long marketMaxPrice = 1000;
    public static long marketSellPrice = 1500;
    public static String marketItemFilter = "bell";
    public static double reachDistance = 5.0, flySpeed = 0.6, boatSpeed = 0.8;
    public static double auraRange = 4.0, speedMultiplier = 1.35;
    private static KeyBinding menuKey;
    private static boolean zoomApplied = false, gammaApplied = false;
    private static int previousFov = 70;
    private static double previousGamma = 1.0;
    private static int clickDelay = 0, auraDelay = 0;

    @Override public void onInitializeClient() {
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.darkclient.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_U, "category.darkclient"
        ));
        ClientTickEvents.END_CLIENT_TICK.register(client -> tick(client));
        HudRenderCallback.EVENT.register((drawContext, tickCounter) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (coordinatesHud && client.player != null) {
                Vec3d p = client.player.getPos();
                String coords = String.format("XYZ  %.1f  %.1f  %.1f", p.x, p.y, p.z);
                drawContext.drawText(client.textRenderer, Text.literal(coords), 8, 8, 0xFFFFFFFF, true);
            }
            if (killAura || aimAssist || autoClicker || triggerBot || speed || noFall || fullbright) {
                drawContext.drawText(client.textRenderer, Text.literal("DARKCLIENT 1.21.4"), 8, 22, 0xFFB58CFF, true);
            }
        });
    }

    private static void tick(MinecraftClient client) {
        while (menuKey.wasPressed()) {
            if (client.currentScreen instanceof DarkMenuScreen) client.setScreen(null);
            else client.setScreen(new DarkMenuScreen());
        }
        if (client.player == null || client.world == null || client.interactionManager == null) {
            restoreVisualOptions(client);
            return;
        }
        ClientPlayerEntity player = client.player;
        if (auraDelay > 0) auraDelay--;

        if (autoTotem) AutoTotem.tick(client);
        MarketAutomation.tick(client);
        if (autoSprint && client.options.forwardKey.isPressed() && !client.options.sneakKey.isPressed()
                && !player.isUsingItem()) player.setSprinting(true);

        if (zoom && !zoomApplied) {
            previousFov = client.options.getFov().getValue();
            zoomApplied = true;
        }
        if (zoomApplied) {
            if (zoom) client.options.getFov().setValue(30);
            else { client.options.getFov().setValue(previousFov); zoomApplied = false; }
        }

        if (fullbright && !gammaApplied) {
            previousGamma = client.options.getGamma().getValue();
            gammaApplied = true;
        }
        if (gammaApplied) {
            if (fullbright) client.options.getGamma().setValue(16.0);
            else { client.options.getGamma().setValue(previousGamma); gammaApplied = false; }
        }

        if (fly) {
            player.getAbilities().setFlySpeed((float) flySpeed);
            if (!player.getAbilities().allowFlying) {
                player.getAbilities().allowFlying = true;
                player.getAbilities().flying = true;
                player.sendAbilitiesUpdate();
            }
        } else if (player.getAbilities().allowFlying && !player.isCreative() && !player.isSpectator()) {
            player.getAbilities().allowFlying = false;
            player.getAbilities().flying = false;
            player.sendAbilitiesUpdate();
        }

        if (boatFly && player.getVehicle() != null) {
            var vehicle = player.getVehicle();
            double y = client.options.jumpKey.isPressed() ? boatSpeed
                    : client.options.sneakKey.isPressed() ? -boatSpeed : 0;
            vehicle.setVelocity(vehicle.getVelocity().x, y, vehicle.getVelocity().z);
        }

        if (speed && player.isOnGround() && player.input.movementForward > 0) {
            Vec3d v = player.getVelocity();
            double yaw = Math.toRadians(player.getYaw());
            double forward = player.input.movementForward;
            double strafe = player.input.movementSideways;
            double length = Math.sqrt(forward * forward + strafe * strafe);
            if (length > 0) {
                double x = (-Math.sin(yaw) * forward + Math.cos(yaw) * strafe) / length;
                double z = (Math.cos(yaw) * forward + Math.sin(yaw) * strafe) / length;
                player.setVelocity(x * 0.22 * speedMultiplier, v.y, z * 0.22 * speedMultiplier);
            }
        }
        if (noFall && player.fallDistance > 2.5f && player.getVelocity().y < 0) {
            player.fallDistance = 0;
        }

        if (aimAssist) aimAtNearestPlayer(client, player);
        if (killAura && auraDelay <= 0) {
            PlayerEntity target = nearestPlayer(client, player, auraRange);
            if (target != null) {
                client.interactionManager.attackEntity(player, target);
                player.swingHand(net.minecraft.util.Hand.MAIN_HAND);
                auraDelay = 10;
            }
        }
        if (autoClicker && client.options.attackKey.isPressed() && clickDelay-- <= 0) {
            if (client.crosshairTarget instanceof EntityHitResult hit && hit.getEntity() != player) {
                client.interactionManager.attackEntity(player, hit.getEntity());
                player.swingHand(net.minecraft.util.Hand.MAIN_HAND);
            }
            clickDelay = 2;
        }
        if (triggerBot && client.crosshairTarget instanceof EntityHitResult hit
                && hit.getEntity() instanceof PlayerEntity target && target != player && auraDelay <= 0) {
            client.interactionManager.attackEntity(player, target);
            player.swingHand(net.minecraft.util.Hand.MAIN_HAND);
            auraDelay = 5;
        }
    }

    private static PlayerEntity nearestPlayer(MinecraftClient client, ClientPlayerEntity self, double range) {
        PlayerEntity best = null;
        double bestDistance = range * range;
        for (PlayerEntity candidate : client.world.getPlayers()) {
            if (candidate == self || candidate.isSpectator() || candidate.isCreative()) continue;
            double d = self.squaredDistanceTo(candidate);
            if (d < bestDistance) { bestDistance = d; best = candidate; }
        }
        return best;
    }

    private static void aimAtNearestPlayer(MinecraftClient client, ClientPlayerEntity player) {
        PlayerEntity target = nearestPlayer(client, player, auraRange);
        if (target == null) return;
        Vec3d delta = target.getEyePos().subtract(player.getEyePos());
        double horizontal = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
        float yaw = (float) (Math.toDegrees(Math.atan2(delta.z, delta.x)) - 90.0);
        float pitch = (float) -Math.toDegrees(Math.atan2(delta.y, horizontal));
        player.setYaw(player.getYaw() + net.minecraft.util.math.MathHelper.wrapDegrees(yaw - player.getYaw()) * 0.18f);
        player.setPitch(player.getPitch() + (pitch - player.getPitch()) * 0.18f);
    }

    private static void restoreVisualOptions(MinecraftClient client) {
        if (zoomApplied) { client.options.getFov().setValue(previousFov); zoomApplied = false; }
        if (gammaApplied) { client.options.getGamma().setValue(previousGamma); gammaApplied = false; }
    }
}
