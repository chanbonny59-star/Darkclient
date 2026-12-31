package pl.darkclient;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class MarketAutomation {
    private static int cooldown;
    private static int lastClickedSlot = -1;
    private static long lastClickAt;
    private MarketAutomation() {}

    public static void tick(MinecraftClient client) {
        if (cooldown > 0) cooldown--;
        if (!DarkClient.marketAutoBuy || client.player == null || client.interactionManager == null
                || client.currentScreen == null || client.player.currentScreenHandler == null) {
            lastClickedSlot = -1;
            return;
        }
        Screen screen = client.currentScreen;
        if (!screen.getTitle().getString().toLowerCase(Locale.ROOT).contains("rynek")) return;
        if (cooldown > 0) return;

        var handler = client.player.currentScreenHandler;
        int confirmationSlot = -1;
        int listingSlot = -1;
        for (Slot slot : handler.slots) {
            if (!slot.hasStack()) continue;
            ItemStack stack = slot.getStack();
            String all = (stack.getName().getString() + " " + stack.getItem().toString()
                    + " " + loreOf(stack)).toLowerCase(Locale.ROOT);

            if (all.contains("anuluj transakcje") || all.contains("anuluj transakcję")) continue;
            if (all.contains("zakup produkt") && all.contains("kliknij lewym")) {
                confirmationSlot = slot.id;
                break;
            }
            if (!all.contains("kliknij lewym") || !all.contains("zakup")) continue;

            String filter = DarkClient.marketItemFilter == null ? "" : DarkClient.marketItemFilter.trim().toLowerCase(Locale.ROOT);
            if (!filter.isEmpty() && !filter.equals("any") && !all.contains(filter)) continue;
            long price = extractPrice(all);
            if (price < 0 || price > DarkClient.marketMaxPrice) continue;
            listingSlot = slot.id;
            break;
        }

        long now = System.currentTimeMillis();
        if (confirmationSlot >= 0 && now - lastClickAt > 700) {
            client.interactionManager.clickSlot(handler.syncId, confirmationSlot, 0,
                    net.minecraft.screen.slot.SlotActionType.PICKUP, client.player);
            lastClickAt = now;
            cooldown = 12;
            lastClickedSlot = confirmationSlot;
            return;
        }
        if (listingSlot >= 0 && listingSlot != lastClickedSlot && now - lastClickAt > 700) {
            client.interactionManager.clickSlot(handler.syncId, listingSlot, 0,
                    net.minecraft.screen.slot.SlotActionType.PICKUP, client.player);
            lastClickAt = now;
            lastClickedSlot = listingSlot;
            cooldown = 10;
        }
    }

    private static String loreOf(ItemStack stack) {
        LoreComponent lore = stack.get(DataComponentTypes.LORE);
        if (lore == null) return "";
        StringBuilder out = new StringBuilder();
        for (Text line : lore.lines()) out.append(line.getString()).append(' ');
        return out.toString();
    }

    private static long extractPrice(String text) {
        Matcher matcher = Pattern.compile("\\$\\s*([0-9][0-9,]*)([kKmM]?)").matcher(text);
        long best = -1;
        while (matcher.find()) {
            try {
                long value = Long.parseLong(matcher.group(1).replace(",", ""));
                String suffix = matcher.group(2).toLowerCase(Locale.ROOT);
                if (suffix.equals("k")) value = Math.multiplyExact(value, 1_000L);
                if (suffix.equals("m")) value = Math.multiplyExact(value, 1_000_000L);
                best = Math.max(best, value);
            } catch (NumberFormatException | ArithmeticException ignored) {
                // Skip malformed prices.
            }
        }
        return best;
    }
}
