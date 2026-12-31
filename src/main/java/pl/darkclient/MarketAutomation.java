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
    public static String status = "STOPPED";
    public static int currentPage = 0;
    public static int totalPages = 0;
    public static int scannedPages = 0;
    private static int cooldown;
    private static int lastClickedSlot = -1;
    private static long lastClickAt;
    private static int lastPage = -1;
    private static long lastPageChangeAt;

    private MarketAutomation() {}

    public static void tick(MinecraftClient client) {
        if (cooldown > 0) cooldown--;
        if (!DarkClient.marketAutoBuy || client.player == null || client.interactionManager == null
                || client.currentScreen == null || client.player.currentScreenHandler == null) {
            if (!DarkClient.marketAutoBuy) status = "STOPPED";
            lastClickedSlot = -1;
            return;
        }
        Screen screen = client.currentScreen;
        String title = screen.getTitle().getString();
        if (!title.toLowerCase(Locale.ROOT).contains("rynek")) {
            status = "OPEN /RYNEK TO SCAN";
            return;
        }
        Matcher pageMatcher = Pattern.compile("\\((\\d+)\\s*/\\s*(\\d+)\\)").matcher(title);
        if (pageMatcher.find()) {
            currentPage = Integer.parseInt(pageMatcher.group(1));
            totalPages = Integer.parseInt(pageMatcher.group(2));
            if (currentPage != lastPage) {
                lastPage = currentPage;
                scannedPages++;
                lastPageChangeAt = System.currentTimeMillis();
                lastClickedSlot = -1;
            }
        }
        status = "SCANNING " + currentPage + "/" + totalPages;
        if (cooldown > 0) return;

        var handler = client.player.currentScreenHandler;
        int confirmationSlot = -1;
        int listingSlot = -1;
        int nextPageSlot = -1;
        int previousPageSlot = -1;

        for (Slot slot : handler.slots) {
            if (!slot.hasStack()) continue;
            ItemStack stack = slot.getStack();
            String name = stack.getName().getString();
            String all = (name + " " + stack.getItem().toString() + " " + loreOf(stack)).toLowerCase(Locale.ROOT);

            if (all.contains("następna strona") || all.contains("nastepna strona")) nextPageSlot = slot.id;
            if (all.contains("poprzednia strona")) previousPageSlot = slot.id;

            if (all.contains("anuluj transakcje") || all.contains("anuluj transakcję")) continue;

            if (all.contains("zakup produkt") && all.contains("kliknij lewym")) {
                String filter = filter();
                boolean itemMatches = filter.isEmpty() || filter.equals("any") || all.contains(filter);
                long confirmPrice = extractPrice(all);
                if (itemMatches && confirmPrice >= 0 && confirmPrice <= DarkClient.marketMaxPrice) {
                    confirmationSlot = slot.id;
                } else {
                    status = "CONFIRMATION DOES NOT MATCH FILTER/PRICE";
                }
                break;
            }

            if (!all.contains("kliknij lewym") || !all.contains("zakup")) continue;
            String filter = filter();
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
            cooldown = 14;
            lastClickedSlot = confirmationSlot;
            status = "BUY CONFIRMED";
            return;
        }
        if (listingSlot >= 0 && listingSlot != lastClickedSlot && now - lastClickAt > 700) {
            client.interactionManager.clickSlot(handler.syncId, listingSlot, 0,
                    net.minecraft.screen.slot.SlotActionType.PICKUP, client.player);
            lastClickAt = now;
            lastClickedSlot = listingSlot;
            cooldown = 12;
            status = "MATCH FOUND - CHECKING PURCHASE";
            return;
        }

        if (listingSlot < 0 && nextPageSlot >= 0 && now - lastClickAt > 700) {
            client.interactionManager.clickSlot(handler.syncId, nextPageSlot, 0,
                    net.minecraft.screen.slot.SlotActionType.PICKUP, client.player);
            lastClickAt = now;
            cooldown = 12;
            status = "NEXT PAGE";
            return;
        }
        if (listingSlot < 0 && nextPageSlot < 0 && previousPageSlot >= 0 && currentPage > 1
                && now - lastClickAt > 700) {
            client.interactionManager.clickSlot(handler.syncId, previousPageSlot, 0,
                    net.minecraft.screen.slot.SlotActionType.PICKUP, client.player);
            lastClickAt = now;
            cooldown = 12;
            status = "RETURNING TO PAGE 1";
            return;
        }
        if (listingSlot < 0 && nextPageSlot < 0 && currentPage <= 1) status = "SCAN COMPLETE / WAITING";
    }

    private static String filter() {
        return DarkClient.marketItemFilter == null ? "" : DarkClient.marketItemFilter.trim().toLowerCase(Locale.ROOT);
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
                // Ignore malformed prices.
            }
        }
        return best;
    }
}
