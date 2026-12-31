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
    public static int currentPage = 0, totalPages = 0, scannedPages = 0;
    private static int cooldown, lastClickedSlot = -1, lastPage = -1;
    private static long lastClickAt;
    private static boolean commandSent, listingPending;
    private static String pendingItem = "";
    private static long pendingSellPrice;
    private static int inventoryCountBefore = -1;
    private static int sellDelay = -1;
    private static boolean cyclePending;
    private static int sortAttempts;
    private static boolean pagePending;
    private static int requestedPage;
    private static long pageWaitStarted;
    private static final int PAGES_PER_CYCLE = 10;

    private MarketAutomation() {}

    public static void start(MinecraftClient client) {
        reset();
        DarkClient.marketAutoBuy = true;
        if (client.player != null && client.getNetworkHandler() != null) {
            client.getNetworkHandler().sendChatCommand("rynek");
            commandSent = true;
            status = "OPENING MARKET";
        } else status = "WAITING FOR PLAYER";
    }

    public static void stop() {
        DarkClient.marketAutoBuy = false;
        status = "STOPPED";
        commandSent = false;
        listingPending = false;
    }

    private static void reset() {
        currentPage = 0; totalPages = 0; scannedPages = 0;
        cooldown = 25; lastClickedSlot = -1; lastPage = -1;
        lastClickAt = System.currentTimeMillis();
        commandSent = false; listingPending = false; pendingItem = ""; sellDelay = -1;
        cyclePending = false; sortAttempts = 0; pagePending = false; requestedPage = 0;
    }

    public static void tick(MinecraftClient client) {
        if (!DarkClient.marketAutoBuy) { status = "STOPPED"; return; }
        if (client.player == null || client.interactionManager == null || client.getNetworkHandler() == null) {
            status = "WAITING FOR PLAYER";
            return;
        }
        if (cooldown > 0) cooldown--;
        if (sellDelay >= 0) {
            if (sellDelay > 0) sellDelay--;
            else {
                int count = countInventory(client, pendingItem);
                if (count > inventoryCountBefore && pendingSellPrice > 0) {
                    client.getNetworkHandler().sendChatCommand("wystaw 1 " + pendingSellPrice);
                    status = "LIST COMMAND SENT: " + pendingItem + " $" + pendingSellPrice;
                } else status = "BOUGHT ITEM NOT VERIFIED IN INVENTORY - NOT LISTED";
                sellDelay = -1;
            }
        }
        if (client.currentScreen == null) {
            if (!commandSent) {
                client.getNetworkHandler().sendChatCommand("rynek");
                commandSent = true;
                status = "OPENING MARKET";
                cooldown = 25;
            }
            return;
        }
        Screen screen = client.currentScreen;
        String title = screen.getTitle().getString();
        if (!title.toLowerCase(Locale.ROOT).contains("rynek")) {
            status = "WAITING FOR MARKET GUI";
            return;
        }
        commandSent = true;
        Matcher pageMatcher = Pattern.compile("\\((\\d+)\\s*/\\s*(\\d+)\\)").matcher(title);
        if (pageMatcher.find()) {
            currentPage = Integer.parseInt(pageMatcher.group(1));
            totalPages = Integer.parseInt(pageMatcher.group(2));
            if (currentPage != lastPage) {
                lastPage = currentPage;
                scannedPages++;
                lastClickedSlot = -1;
                status = "SCANNING " + currentPage + "/" + totalPages;
                cooldown = 7;
            }
        }
        if (cooldown > 0) return;

        var handler = client.player.currentScreenHandler;
        int confirmationSlot = -1, listingSlot = -1, nextPageSlot = -1, sortSlot = -1;
        boolean newestSelected = false;
        String candidateItem = "";
        boolean confirmationGui = false;

        for (Slot slot : handler.slots) {
            if (!slot.hasStack()) continue;
            ItemStack stack = slot.getStack();
            String itemName = stack.getName().getString();
            String all = (itemName + " " + stack.getItem().toString() + " " + loreOf(stack)).toLowerCase(Locale.ROOT);
            if (normalize(itemName).contains("nastepna strona")
                    || normalize(loreOf(stack)).contains("nastepna strona")) nextPageSlot = slot.id;
            if (all.contains("sortowanie")) {
                sortSlot = slot.id;
                String lore = loreOf(stack).toLowerCase(Locale.ROOT);
                newestSelected = lore.contains("najnowsze") && (lore.contains("➤ najnowsze")
                        || lore.contains("▶ najnowsze") || lore.contains("> najnowsze"));
            }
            if (all.contains("zakup produkt")) {
                confirmationGui = true;
                if (all.contains("kliknij lewym") && listingPending) confirmationSlot = slot.id;
                continue;
            }
            if (all.contains("anuluj transakcje") || all.contains("anuluj transakcję")) continue;
            if (!all.contains("kliknij lewym") || !all.contains("zakup")) continue;
            String filter = filter();
            String normalizedName = normalize(itemName);
            if (!filter.isEmpty() && !filter.equals("any")
                    && !normalizedName.equals(filter) && !normalizedName.contains(filter)) continue;
            long price = extractPrice(all);
            if (price < 0 || price > DarkClient.marketMaxPrice) continue;
            listingSlot = slot.id;
            candidateItem = itemName;
            break;
        }

        long now = System.currentTimeMillis();
        if (sortSlot >= 0 && !newestSelected && sortAttempts < 5 && now - lastClickAt > 450) {
            client.interactionManager.clickSlot(handler.syncId, sortSlot, 0,
                    net.minecraft.screen.slot.SlotActionType.PICKUP, client.player);
            lastClickAt = now;
            sortAttempts++;
            cooldown = 12;
            status = "SETTING SORT: NEWEST (" + sortAttempts + "/5)";
            return;
        }
        if (sortSlot >= 0 && newestSelected) status = "SORT: NEWEST";
        if (sortSlot >= 0 && !newestSelected && sortAttempts >= 5) {
            status = "COULD NOT VERIFY NEWEST SORT - STOPPING";
            stop();
            return;
        }

        if (confirmationSlot >= 0 && listingPending && now - lastClickAt > 800) {
            client.interactionManager.clickSlot(handler.syncId, confirmationSlot, 0,
                    net.minecraft.screen.slot.SlotActionType.PICKUP, client.player);
            lastClickAt = now;
            cooldown = 35;
            status = "PURCHASE CONFIRMED: " + pendingItem;
            listingPending = false;
            pendingSellPrice = DarkClient.marketSellPrice;
            sellDelay = 25;
            return;
        }
        if (confirmationGui) {
            status = "CHECKING PURCHASE CONFIRMATION";
            return;
        }
        if (listingSlot >= 0 && now - lastClickAt > 800) {
            pendingItem = candidateItem;
            pendingSellPrice = DarkClient.marketSellPrice;
            inventoryCountBefore = countInventory(client, pendingItem);
            listingPending = true;
            client.interactionManager.clickSlot(handler.syncId, listingSlot, 0,
                    net.minecraft.screen.slot.SlotActionType.PICKUP, client.player);
            lastClickAt = now;
            cooldown = 10;
            status = "MATCH: " + pendingItem + " - REVIEWING";
            return;
        }
        if (pagePending) {
            if (now - pageWaitStarted < 2500) {
                status = "WAITING FOR PAGE " + (requestedPage + 1);
                return;
            }
            pagePending = false;
            status = "PAGE CHANGE TIMEOUT - RETRYING";
        }
        if (nextPageSlot >= 0 && currentPage >= PAGES_PER_CYCLE && now - lastClickAt > 450) {
            client.player.closeHandledScreen();
            cyclePending = true;
            commandSent = false;
            lastPage = -1;
            scannedPages = 0;
            sortAttempts = 0;
            cooldown = 40;
            status = "CYCLE COMPLETE - REOPENING MARKET";
            return;
        }
        if (nextPageSlot >= 0 && now - lastClickAt > 450) {
            client.interactionManager.clickSlot(handler.syncId, nextPageSlot, 0,
                    net.minecraft.screen.slot.SlotActionType.PICKUP, client.player);
            lastClickAt = now;
            cooldown = 8;
            status = "NEXT PAGE " + currentPage + "/" + totalPages;
            return;
        }
        if (nextPageSlot < 0) status = "NEXT PAGE BUTTON NOT FOUND - " + currentPage + "/" + totalPages;
    }

    private static boolean isNewestSelected(ItemStack stack) {
        LoreComponent lore = stack.get(DataComponentTypes.LORE);
        if (lore == null) return false;
        for (Text line : lore.lines()) {
            String value = normalize(line.getString());
            if (!value.contains("najnowsze")) continue;
            String raw = line.getString().trim();
            boolean marker = raw.startsWith("➤") || raw.startsWith("▶") || raw.startsWith(">");
            var color = line.getStyle().getColor();
            boolean highlighted = color != null && ((color.getRgb() & 0xFFFF00) == 0xFFFF00
                    || (color.getRgb() & 0xFFFFFF) == 0xFFFF55);
            if (marker || highlighted) return true;
        }
        return false;
    }

    private static int countInventory(MinecraftClient client, String itemName) {
        if (client.player == null) return 0;
        int count = 0;
        String target = normalize(itemName);
        for (ItemStack stack : client.player.getInventory().main) {
            if (!stack.isEmpty() && normalize(stack.getName().getString()).equals(target))
                count += stack.getCount();
        }
        return count;
    }

    private static String filter() {
        return DarkClient.marketItemFilter == null ? "" : normalize(DarkClient.marketItemFilter);
    }
    private static String normalize(String s) {
        return s.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", " ").trim().replaceAll("\\s+", " ");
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
            } catch (NumberFormatException | ArithmeticException ignored) {}
        }
        return best;
    }
}
