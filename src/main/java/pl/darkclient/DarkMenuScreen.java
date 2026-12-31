package pl.darkclient;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

public class DarkMenuScreen extends Screen {
    private static final int PANEL_W = 500;
    private static final int PANEL_H = 360;
    private boolean marketTab = false;
    private TextFieldWidget itemField, buyPriceField, sellPriceField;

    public DarkMenuScreen() { super(Text.literal("DarkClient")); }

    @Override protected void init() {
        int x = width / 2 - PANEL_W / 2;
        int y = height / 2 - PANEL_H / 2;
        addDrawableChild(ButtonWidget.builder(Text.literal("MODULES"), b -> { marketTab = false; clearAndInit(); })
            .dimensions(x + 16, y + 48, 225, 22).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("AUTO RYNEK"), b -> { marketTab = true; clearAndInit(); })
            .dimensions(x + 259, y + 48, 225, 22).build());

        if (marketTab) initMarket(x, y);
        else initModules(x, y);
    }

    private void initModules(int x, int y) {
        int left = x + 16, right = x + 259, top = y + 82, row = 27;
        addDrawableChild(toggle("Auto Totem", () -> DarkClient.autoTotem, v -> DarkClient.autoTotem = v, left, top));
        addDrawableChild(toggle("KillAura", () -> DarkClient.killAura, v -> DarkClient.killAura = v, right, top));
        addDrawableChild(toggle("Aim Assist", () -> DarkClient.aimAssist, v -> DarkClient.aimAssist = v, left, top+row));
        addDrawableChild(toggle("Auto Clicker", () -> DarkClient.autoClicker, v -> DarkClient.autoClicker = v, right, top+row));
        addDrawableChild(toggle("Trigger Bot", () -> DarkClient.triggerBot, v -> DarkClient.triggerBot = v, left, top+row*2));
        addDrawableChild(valueButton("Aura range", () -> DarkClient.auraRange, 2, 6, .5, v -> DarkClient.auraRange=v, right, top+row*2));
        addDrawableChild(toggle("Speed", () -> DarkClient.speed, v -> DarkClient.speed=v, left, top+row*3));
        addDrawableChild(valueButton("Speed multiplier", () -> DarkClient.speedMultiplier, 1.1, 2, .1, v -> DarkClient.speedMultiplier=v, right, top+row*3));
        addDrawableChild(toggle("NoFall", () -> DarkClient.noFall, v -> DarkClient.noFall=v, left, top+row*4));
        addDrawableChild(toggle("Fly", () -> DarkClient.fly, v -> DarkClient.fly=v, right, top+row*4));
        addDrawableChild(toggle("Boat Fly", () -> DarkClient.boatFly, v -> DarkClient.boatFly=v, left, top+row*5));
        addDrawableChild(toggle("Auto Sprint", () -> DarkClient.autoSprint, v -> DarkClient.autoSprint=v, right, top+row*5));
        addDrawableChild(toggle("Zoom", () -> DarkClient.zoom, v -> DarkClient.zoom=v, left, top+row*6));
        addDrawableChild(toggle("Fullbright", () -> DarkClient.fullbright, v -> DarkClient.fullbright=v, right, top+row*6));
        addDrawableChild(toggle("Coordinates HUD", () -> DarkClient.coordinatesHud, v -> DarkClient.coordinatesHud=v, left, top+row*7));
    }

    private void initMarket(int x, int y) {
        int lx=x+28, rx=x+260, top=y+92, fieldW=210;
        itemField = new TextFieldWidget(textRenderer, lx, top+18, fieldW, 22, Text.literal("Item"));
        itemField.setMaxLength(64);
        itemField.setText(DarkClient.marketItemFilter);
        addDrawableChild(itemField);
        buyPriceField = new TextFieldWidget(textRenderer, rx, top+18, fieldW, 22, Text.literal("Buy max"));
        buyPriceField.setMaxLength(12);
        buyPriceField.setText(Long.toString(DarkClient.marketMaxPrice));
        buyPriceField.setTextPredicate(s -> s.isEmpty() || s.matches("[0-9]{0,12}"));
        addDrawableChild(buyPriceField);
        sellPriceField = new TextFieldWidget(textRenderer, lx, top+72, fieldW, 22, Text.literal("Sell price"));
        sellPriceField.setMaxLength(12);
        sellPriceField.setText(Long.toString(DarkClient.marketSellPrice));
        sellPriceField.setTextPredicate(s -> s.isEmpty() || s.matches("[0-9]{0,12}"));
        addDrawableChild(sellPriceField);

        addDrawableChild(ButtonWidget.builder(Text.literal(DarkClient.marketAutoBuy ? "STOP BOT" : "START AUTO BUY"), b -> {
            saveMarketFields();
            if (DarkClient.marketAutoBuy) MarketAutomation.stop();
            else MarketAutomation.start(MinecraftClient.getInstance());
            b.setMessage(Text.literal(DarkClient.marketAutoBuy ? "STOP BOT" : "START AUTO BUY"));
        }).dimensions(rx, top+72, fieldW, 24).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("SAVE SETTINGS"), b -> saveMarketFields())
            .dimensions(lx, top+126, fieldW, 24).build());
    }

    private void saveMarketFields() {
        if (itemField != null) DarkClient.marketItemFilter = itemField.getText().trim();
        if (buyPriceField != null && !buyPriceField.getText().isBlank())
            DarkClient.marketMaxPrice = Long.parseLong(buyPriceField.getText());
        if (sellPriceField != null && !sellPriceField.getText().isBlank())
            DarkClient.marketSellPrice = Long.parseLong(sellPriceField.getText());
    }

    private ButtonWidget toggle(String name, java.util.function.BooleanSupplier get, java.util.function.Consumer<Boolean> set, int x, int y) {
        return ButtonWidget.builder(label(name,get.getAsBoolean()), b -> { boolean n=!get.getAsBoolean(); set.accept(n); b.setMessage(label(name,n)); })
            .dimensions(x,y,225,22).build();
    }
    private ButtonWidget valueButton(String name, java.util.function.DoubleSupplier get,double min,double max,double step,java.util.function.DoubleConsumer set,int x,int y) {
        return ButtonWidget.builder(valueLabel(name,get.getAsDouble()), b -> { double n=get.getAsDouble()+step; if(n>max+.0001)n=min; set.accept(n); b.setMessage(valueLabel(name,n)); })
            .dimensions(x,y,225,22).build();
    }
    private Text label(String n,boolean on){return Text.literal(n+"   "+(on?"ON":"OFF"));}
    private Text valueLabel(String n,double v){return Text.literal(n+"   "+String.format("%.1f",v));}

    @Override public void render(DrawContext c,int mx,int my,float delta) {
        renderBackground(c,mx,my,delta);
        int x=width/2-PANEL_W/2,y=height/2-PANEL_H/2;
        c.fill(x,y,x+PANEL_W,y+PANEL_H,0xF010111A);
        c.fill(x,y,x+PANEL_W,y+3,0xFF985BFF);
        c.drawText(textRenderer,"DARKCLIENT",x+18,y+15,0xFFF7F2FF,false);
        c.drawText(textRenderer,marketTab?"MARKET AUTOMATION":"COMBAT  /  MOVEMENT  /  VISUALS",x+18,y+31,0xFFAAA2B8,false);
        c.fill(x+16,y+76,x+PANEL_W-16,y+77,0xFF34303F);
        if(marketTab) {
            c.drawText(textRenderer,"ITEM / BLOCK NAME",x+28,y+92,0xFFCEC3E8,false);
            c.drawText(textRenderer,"MAX BUY PRICE ($)",x+260,y+92,0xFFCEC3E8,false);
            c.drawText(textRenderer,"TARGET SELL PRICE ($)",x+28,y+146,0xFFCEC3E8,false);
            c.drawText(textRenderer,"BOT STATUS: " + MarketAutomation.status,x+28,y+214,0xFFB58AFF,false);
            c.drawText(textRenderer,"PAGE: " + MarketAutomation.currentPage + "/" + MarketAutomation.totalPages
                + "   |   PAGES VISITED: " + MarketAutomation.scannedPages,x+28,y+230,0xFFAAA2B8,false);
            c.drawText(textRenderer,"Sell price is saved as a target; auto-listing is not active yet.",x+28,y+246,0xFFFFC56B,false);
        }
        super.render(c,mx,my,delta);
        c.drawCenteredTextWithShadow(textRenderer,"U  CLOSE     •     FABRIC 1.21.4",width/2,y+PANEL_H-18,0xFFAAA2B8);
    }
    @Override public boolean shouldPause(){return false;}
}