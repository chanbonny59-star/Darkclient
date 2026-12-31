package pl.darkclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;

final class AutoTotem {
    private AutoTotem() {}
    static void tick(MinecraftClient client) {
        if (client.player == null || client.interactionManager == null) return;
        var player = client.player;
        if (!player.getOffHandStack().isEmpty()) return;
        int slot = -1;
        for (int i = 0; i < player.getInventory().size(); i++) {
            if (player.getInventory().getStack(i).isOf(Items.TOTEM_OF_UNDYING)) { slot = i; break; }
        }
        if (slot < 0) return;
        int screenSlot = slot < 9 ? slot + 36 : slot;
        client.interactionManager.clickSlot(player.playerScreenHandler.syncId, screenSlot, 40,
            SlotActionType.SWAP, player);
    }
}
