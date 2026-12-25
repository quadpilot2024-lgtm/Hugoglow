package de.hugoglow;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.function.Consumer;
import java.util.List;
import java.util.TreeMap;

public class MenuScreen extends Screen {
    private static final int W = 300, H = 222, ROWS = 5, MONEY_ROWS = 4, ACCENT = 0xFF8B5CF6;
    private static final int[] COLORS = {0xFF4040, 0xFFA020, 0xFFE640, 0x40FF60, 0x40E0FF, 0x4070FF, 0xC050FF, 0xFFFFFF};
    private static final String[] COLOR_NAMES = {"Rot", "Orange", "Gelb", "Grün", "Cyan", "Blau", "Lila", "Weiß"};

    private static final String[] TABS = {"Leuchten", "Swing", "Gewinn", "Stacks", "Geld"};
    // static: Eingaben bleiben beim erneuten Öffnen erhalten
    private static int tab, stackSize = 64;
    private static String qty = "", buy = "", sell = "", count = "", amount = "", note = "";
    private static final String[] THEMES = {"Lila", "Holz", "Rainbow", "Winter"};
    private int page, left, top;
    private final List<String> names = new ArrayList<>();
    private final List<PlayerListEntry> entries = new ArrayList<>();
    private final List<String> itemIds = new ArrayList<>();

    public MenuScreen() {
        super(Text.literal("HugoGlow"));
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        button(left + W - 80, top + 1, 78, THEMES[theme()],
                () -> Config.data.theme = (theme() + 1) % THEMES.length);
        for (int i = 0; i < TABS.length; i++) {
            int t = i;
            button(left + 10 + i * 57, top + 26, 52, (tab == i ? "§d§l" : "") + TABS[i], () -> { tab = t; page = 0; });
        }
        switch (tab) {
            case 0 -> initGlow();
            case 1 -> initSwing();
            case 2 -> initProfit();
            case 3 -> initStacks();
            default -> initMoney();
        }
    }

    private void field(int x, int y, int w, String hint, String value, Consumer<String> onChange) {
        TextFieldWidget f = new TextFieldWidget(textRenderer, x, y, w, 18, Text.literal(hint));
        f.setMaxLength(24);
        f.setText(value);
        f.setPlaceholder(Text.literal("§8" + hint));
        f.setChangedListener(onChange);
        addDrawableChild(f);
    }

    private void initProfit() {
        field(left + 150, top + 56, 140, "z.B. 1728", qty, v -> qty = v);
        field(left + 150, top + 80, 140, "z.B. 10", buy, v -> buy = v);
        field(left + 150, top + 104, 140, "z.B. 15", sell, v -> sell = v);
    }

    private void initStacks() {
        field(left + 150, top + 56, 140, "z.B. 5000", count, v -> count = v);
        button(left + 150, top + 80, 140, "Stackgröße: " + stackSize,
                () -> stackSize = stackSize == 64 ? 16 : stackSize == 16 ? 1 : 64);
    }

    private void initMoney() {
        field(left + 10, top + 52, 80, "Betrag", amount, v -> amount = v);
        field(left + 94, top + 52, 100, "Notiz", note, v -> note = v);
        button(left + 198, top + 51, 44, "§a+ Ein", () -> addMoney(false));
        button(left + 246, top + 51, 44, "§c- Aus", () -> addMoney(true));
        int total = Config.data.money.size();
        pager(total, MONEY_ROWS);
        for (int i = 0; i < MONEY_ROWS && page * MONEY_ROWS + i < total; i++) {
            Config.Entry entry = Config.data.money.get(page * MONEY_ROWS + i);
            button(left + 270, top + 94 + i * 24, 20, "§cX", () -> Config.data.money.remove(entry));
        }
    }

    private void addMoney(boolean expense) {
        BigDecimal value = Calc.parse(amount);
        if (value == null || value.signum() == 0) return;
        Config.Entry entry = new Config.Entry();
        entry.amount = (expense ? value.negate() : value).toPlainString();
        entry.note = note;
        entry.date = LocalDate.now().format(DateTimeFormatter.ofPattern("dd.MM."));
        Config.data.money.add(0, entry); // neueste zuerst
        amount = "";
        note = "";
        page = 0;
    }

    private void line(DrawContext ctx, String text, int x, int y, int color) {
        ctx.drawTextWithShadow(textRenderer, text, left + x, top + y, color);
    }

    private void renderProfit(DrawContext ctx) {
        line(ctx, "Menge (Stück)", 12, 61, 0xFFFFFFFF);
        line(ctx, "Einkauf pro Stück", 12, 85, 0xFFFFFFFF);
        line(ctx, "Verkauf pro Stück", 12, 109, 0xFFFFFFFF);
        BigDecimal q = Calc.parse(qty), b = Calc.parse(buy), v = Calc.parse(sell);
        if (q == null || b == null || v == null) {
            line(ctx, "Alle drei Felder ausfüllen", 12, 140, 0xFFAAAAAA);
            return;
        }
        BigDecimal cost = q.multiply(b), revenue = q.multiply(v), diff = revenue.subtract(cost);
        line(ctx, "Einkaufswert: " + Calc.format(cost), 12, 140, 0xFFFFFFFF);
        line(ctx, "Verkaufswert: " + Calc.format(revenue), 12, 156, 0xFFFFFFFF);
        line(ctx, "Differenz: " + (diff.signum() > 0 ? "+" : "") + Calc.format(diff), 12, 172,
                diff.signum() < 0 ? 0xFFFF5555 : 0xFF55FF55);
    }

    private void renderStacks(DrawContext ctx) {
        line(ctx, "Anzahl Items", 12, 61, 0xFFFFFFFF);
        BigDecimal value = Calc.parse(count);
        if (value == null || value.stripTrailingZeros().scale() > 0 || value.precision() - value.scale() > 15) {
            line(ctx, "Ganze Zahl eingeben", 12, 120, 0xFFAAAAAA);
            return;
        }
        long items = value.longValue();
        long slots = (items + stackSize - 1) / stackSize;
        line(ctx, Calc.stacks(items, stackSize), 12, 120, 0xFF55FF55);
        line(ctx, "Belegte Slots: " + slots, 12, 138, 0xFFFFFFFF);
        line(ctx, "Shulker benötigt: " + (slots + 26) / 27, 12, 154, 0xFFFFFFFF);
    }

    private void renderMoney(DrawContext ctx) {
        BigDecimal in = BigDecimal.ZERO, out = BigDecimal.ZERO;
        for (Config.Entry e : Config.data.money) {
            BigDecimal v = new BigDecimal(e.amount);
            if (v.signum() > 0) in = in.add(v); else out = out.subtract(v);
        }
        line(ctx, "§a+" + Calc.format(in) + "  §c-" + Calc.format(out), 12, 76, 0xFFFFFFFF);
        line(ctx, "Saldo: " + Calc.format(in.subtract(out)), 12, 86, 0xFFFFFFFF);
        for (int i = 0; i < MONEY_ROWS && page * MONEY_ROWS + i < Config.data.money.size(); i++) {
            Config.Entry e = Config.data.money.get(page * MONEY_ROWS + i);
            BigDecimal v = new BigDecimal(e.amount);
            String text = e.date + " " + (v.signum() > 0 ? "+" : "") + Calc.format(v) + "  " + e.note;
            line(ctx, textRenderer.trimToWidth(text, 254), 12, 100 + i * 24,
                    v.signum() > 0 ? 0xFF55FF55 : 0xFFFF5555);
        }
    }

    private ButtonWidget button(int x, int y, int w, String label, Runnable action) {
        return addDrawableChild(ButtonWidget.builder(Text.literal(label), b -> {
            action.run();
            Config.save();
            clearAndInit();
        }).dimensions(x, y, w, 20).build());
    }

    private void pager(int total, int rows) {
        int pages = Math.max(1, (total + rows - 1) / rows);
        page = Math.min(page, pages - 1);
        button(left + 10, top + H - 26, 30, "<", () -> page = Math.max(0, page - 1));
        button(left + 44, top + H - 26, 30, ">", () -> page = Math.min(pages - 1, page + 1));
    }

    private void initGlow() {
        // Online-Spieler plus bereits gespeicherte Spieler
        TreeMap<String, PlayerListEntry> all = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        if (client.getNetworkHandler() != null) {
            for (PlayerListEntry e : client.getNetworkHandler().getListedPlayerListEntries()) {
                String n = e.getProfile().name();
                if (client.player != null && n.equals(client.player.getGameProfile().name())) continue;
                all.put(n, e);
            }
        }
        for (String saved : Config.data.players.keySet()) all.putIfAbsent(saved, null);

        List<String> sorted = new ArrayList<>(all.keySet());
        // ausgewählte Spieler zuerst
        sorted.sort((a, b) -> Boolean.compare(!Config.data.players.containsKey(Config.key(a)),
                                              !Config.data.players.containsKey(Config.key(b))));
        pager(sorted.size(), ROWS);
        names.clear();
        entries.clear();
        for (int i = page * ROWS; i < Math.min(sorted.size(), (page + 1) * ROWS); i++) {
            String name = sorted.get(i), key = Config.key(name);
            int y = top + 52 + names.size() * 28;
            names.add(name);
            entries.add(all.get(name));
            Integer color = Config.data.players.get(key);
            button(left + 160, y, 60, color == null ? "§7Aus" : "§aAn", () -> {
                if (Config.data.players.remove(key) == null) Config.data.players.put(key, COLORS[4]);
            });
            int index = indexOf(color);
            button(left + 224, y, 66, color == null ? "Farbe" : COLOR_NAMES[index], () ->
                    Config.data.players.put(key, COLORS[color == null ? 0 : (index + 1) % COLORS.length]));
        }
        button(left + W - 110, top + H - 26, 100, "Alle: " + (Config.data.glow ? "§aAn" : "§cAus"),
                () -> Config.data.glow = !Config.data.glow);
    }

    private static int indexOf(Integer color) {
        for (int i = 0; color != null && i < COLORS.length; i++) if (COLORS[i] == color) return i;
        return 0;
    }

    private void initSwing() {
        List<String> ids = new ArrayList<>(Config.data.items.keySet());
        ids.sort(null);
        ids.add(0, ""); // "" = Standard für alle anderen Items
        pager(ids.size(), ROWS);
        itemIds.clear();
        for (int i = page * ROWS; i < Math.min(ids.size(), (page + 1) * ROWS); i++) {
            String id = ids.get(i);
            int y = top + 52 + itemIds.size() * 28;
            itemIds.add(id);
            addDrawableChild(new SpeedSlider(left + 130, y, 134, id));
            if (!id.isEmpty()) button(left + 270, y, 20, "§cX", () -> Config.data.items.remove(id));
        }
        ButtonWidget add = button(left + W - 150, top + H - 26, 140, "+ Item in der Hand", () -> {
            ItemStack held = client.player.getMainHandStack();
            Config.data.items.putIfAbsent(Registries.ITEM.getId(held.getItem()).toString(), Config.data.defaultSpeed);
        });
        add.active = client.player != null && !client.player.getMainHandStack().isEmpty();
    }

    private static class SpeedSlider extends SliderWidget {
        private final String id;

        SpeedSlider(int x, int y, int w, String id) {
            super(x, y, w, 20, Text.empty(),
                    ((id.isEmpty() ? Config.data.defaultSpeed : Config.data.items.getOrDefault(id, 100)) - 25) / 275.0);
            this.id = id;
            updateMessage();
        }

        private int percent() {
            return 25 + (int) Math.round(value * 275 / 5) * 5; // 25% bis 300%
        }

        @Override
        protected void updateMessage() {
            setMessage(Text.literal("Speed: " + percent() + "%"));
        }

        @Override
        protected void applyValue() {
            if (id.isEmpty()) Config.data.defaultSpeed = percent();
            else Config.data.items.put(id, percent());
        }
    }

    private static int theme() {
        return Math.floorMod(Config.data.theme, THEMES.length);
    }

    private void drawPanel(DrawContext ctx, int border, int background, int headerTop, int headerBottom) {
        ctx.fill(left - 2, top - 2, left + W + 2, top + H + 2, border);
        ctx.fill(left, top, left + W, top + H, background);
        ctx.fillGradient(left, top, left + W, top + 22, headerTop, headerBottom);
    }

    private void drawWood(DrawContext ctx) {
        drawPanel(ctx, 0xFF3B2412, 0xFF7A5230, 0xFF5C3A1E, 0xFF4A2E17);
        for (int y = 22, row = 0; y < H; y += 20, row++) {
            ctx.fill(left, top + y, left + W, top + y + 2, 0xFF4A2E17); // Fuge
            ctx.fill(left, top + y + 8, left + W, top + y + 9, 0x30000000); // Maserung
            int joint = left + 40 + (row * 97) % (W - 80);
            ctx.fill(joint, top + y, joint + 2, top + Math.min(y + 20, H), 0xFF4A2E17);
        }
    }

    // Farbe wandert mit der Zeit durch den Farbkreis
    private static int rainbow(float offset) {
        float hue = (System.currentTimeMillis() % 4000 / 4000f + offset) % 1f;
        return 0xFF000000 | MathHelper.hsvToRgb(hue, 0.8f, 1f);
    }

    private void drawRainbow(DrawContext ctx) {
        ctx.fill(left, top, left + W, top + H, 0xF0101014);
        for (int x = -3; x < W + 3; x += 3) {
            int color = rainbow((x + 3) / (float) W);
            int end = Math.min(x + 3, W + 3);
            ctx.fill(left + x, top - 3, left + end, top, color);
            ctx.fill(left + x, top + H, left + end, top + H + 3, color);
            ctx.fill(left + x, top + 21, left + end, top + 23, color);
        }
        for (int y = 0; y < H; y += 3) {
            ctx.fill(left - 3, top + y, left, top + y + 3, rainbow(y / (float) H));
            ctx.fill(left + W, top + y, left + W + 3, top + y + 3, rainbow(1 - y / (float) H));
        }
    }

    private void drawWinter(DrawContext ctx) {
        drawPanel(ctx, 0xFFBFE6FF, 0xF00B1E36, 0xFF2B6CB0, 0xFF1A3F6B);
        long time = System.currentTimeMillis() / 45;
        for (int i = 0; i < 60; i++) { // Schneeflocken
            int x = left + 2 + (i * 73) % (W - 6);
            int y = top + 2 + (int) ((i * 41 + time / (1 + i % 3)) % (H - 6));
            int size = 1 + i % 2;
            ctx.fill(x, y, x + size, y + size, 0xB0FFFFFF);
        }
        ctx.fill(left - 4, top - 5, left + W + 4, top - 1, 0xFFFFFFFF); // Schneehaube
        for (int x = 0; x < W; x += 14) {
            ctx.fill(left + x, top - 1, left + x + 6, top + 1 + (x * 7) % 5, 0xFFFFFFFF); // Eiszapfen
        }
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.renderBackground(ctx, mouseX, mouseY, delta);
        switch (theme()) {
            case 1 -> drawWood(ctx);
            case 2 -> drawRainbow(ctx);
            case 3 -> drawWinter(ctx);
            default -> drawPanel(ctx, ACCENT, 0xF0121019, 0xFF4C1D95, 0xFF1E1B4B);
        }
        for (int i = 0; tab < 2 && i < ROWS; i++) {
            ctx.fill(left + 8, top + 50 + i * 28, left + W - 8, top + 74 + i * 28, 0x30FFFFFF);
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(textRenderer, "§lHugoGlow", left + W / 2, top + 7, 0xFFFFFFFF);
        if (tab == 2) {
            renderProfit(ctx);
        } else if (tab == 3) {
            renderStacks(ctx);
        } else if (tab == 4) {
            renderMoney(ctx);
        } else if (tab == 1) {
            for (int i = 0; i < itemIds.size(); i++) {
                int y = top + 54 + i * 28;
                String id = itemIds.get(i);
                if (id.isEmpty()) {
                    ctx.drawTextWithShadow(textRenderer, "Standard", left + 34, y + 4, 0xFFFFFFFF);
                } else {
                    ItemStack stack = new ItemStack(Registries.ITEM.get(Identifier.of(id)));
                    ctx.drawItem(stack, left + 12, y);
                    ctx.drawTextWithShadow(textRenderer,
                            textRenderer.trimToWidth(stack.getName().getString(), 92), left + 34, y + 4, 0xFFFFFFFF);
                }
            }
        } else {
            for (int i = 0; i < names.size(); i++) {
                int y = top + 54 + i * 28;
                if (entries.get(i) != null) PlayerSkinDrawer.draw(ctx, entries.get(i).getSkinTextures(), left + 12, y, 16);
                Integer color = Config.data.players.get(Config.key(names.get(i)));
                ctx.drawTextWithShadow(textRenderer, names.get(i), left + 34, y + 4,
                        color == null ? 0xFFAAAAAA : 0xFF000000 | color);
            }
        }
    }

    @Override
    public void close() {
        Config.save();
        super.close();
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
