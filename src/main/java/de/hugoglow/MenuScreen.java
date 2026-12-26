package de.hugoglow;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.Vec3d;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.List;
import java.util.TreeMap;

public class MenuScreen extends Screen {
    private static final int CW = 380, SIDE = 70, W = CW + SIDE, H = 250, R = 10, ROWS = 6, MONEY_ROWS = 5, ACCENT = 0xFF8B5CF6;

    private static final String[] TABS = {"Leuchten", "Swing", "Gewinn", "Stacks", "Geld", "Kill", "Totem", "Hit", "Partikel"};
    // static: Eingaben bleiben beim erneuten Öffnen erhalten
    private static int tab, stackSize = 64;
    private static String qty = "", buy = "", sell = "", count = "", amount = "", note = "";
    private static final String[] THEMES = {"Lila", "Holz", "Rainbow", "Winter"};
    private int page, left, top;
    private String search = "", particleSearch = "";
    private TextFieldWidget searchBox;
    private final List<String> names = new ArrayList<>();
    private final List<PlayerListEntry> entries = new ArrayList<>();
    private final List<String> itemIds = new ArrayList<>();

    public MenuScreen() {
        super(Text.literal("Floopys Mod"));
    }

    @Override
    protected void init() {
        left = (width - W) / 2 + SIDE; // left = Beginn des Inhalts neben der Seitenleiste
        top = (height - H) / 2;
        button(left + CW - 80, top + 1, 78, THEMES[theme()],
                () -> Config.data.theme = (theme() + 1) % THEMES.length);
        for (int i = 0; i < TABS.length; i++) {
            int t = i;
            button(left - SIDE + 6, top + 28 + i * 23, 62, TABS[i], () -> { tab = t; page = 0; }).selected = tab == i;
        }
        switch (tab) {
            case 0 -> initGlow();
            case 1 -> initSwing();
            case 2 -> initProfit();
            case 3 -> initStacks();
            case 4 -> initMoney();
            case 5 -> initKill();
            case 6 -> initTotem();
            case 7 -> initHit();
            default -> initParticles();
        }
    }

    private TextFieldWidget field(int x, int y, int w, String hint, String value, Consumer<String> onChange) {
        TextFieldWidget f = new TextFieldWidget(textRenderer, x, y, w, 18, Text.literal(hint));
        f.setMaxLength(24);
        f.setText(value);
        f.setPlaceholder(Text.literal("§8" + hint));
        f.setChangedListener(onChange);
        return addDrawableChild(f);
    }

    private void initProfit() {
        field(left + 180, top + 56, 190, "z.B. 1728", qty, v -> qty = v);
        field(left + 180, top + 80, 190, "z.B. 10", buy, v -> buy = v);
        field(left + 180, top + 104, 190, "z.B. 15", sell, v -> sell = v);
    }

    private void initStacks() {
        field(left + 180, top + 56, 190, "z.B. 5000", count, v -> count = v);
        button(left + 180, top + 80, 190, "Stackgröße: " + stackSize,
                () -> stackSize = stackSize == 64 ? 16 : stackSize == 16 ? 1 : 64);
    }

    private void initMoney() {
        field(left + 10, top + 52, 100, "Betrag", amount, v -> amount = v);
        field(left + 114, top + 52, 150, "Notiz", note, v -> note = v);
        button(left + 270, top + 51, 48, "§a+ Ein", () -> addMoney(false));
        button(left + 322, top + 51, 48, "§c- Aus", () -> addMoney(true));
        int total = Config.data.money.size();
        pager(total, MONEY_ROWS);
        for (int i = 0; i < MONEY_ROWS && page * MONEY_ROWS + i < total; i++) {
            Config.Entry entry = Config.data.money.get(page * MONEY_ROWS + i);
            button(left + 350, top + 94 + i * 24, 20, "§cX", () -> Config.data.money.remove(entry));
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
            line(ctx, textRenderer.trimToWidth(text, 330), 12, 100 + i * 24,
                    v.signum() > 0 ? 0xFF55FF55 : 0xFFFF5555);
        }
    }

    static int accent() {
        return switch (theme()) {
            case 1 -> 0xFFC98F4E;
            case 2 -> rainbow(0);
            case 3 -> 0xFF3B9BE0;
            default -> ACCENT;
        };
    }

    private FlatButton button(int x, int y, int w, String label, Runnable action) {
        return addDrawableChild(new FlatButton(x, y, w, 20, Text.literal(label), () -> {
            action.run();
            Config.save();
            clearAndInit();
        }));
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
        String wanted = Config.key(search.trim());
        sorted.removeIf(n -> !Config.key(n).contains(wanted));
        pager(sorted.size(), ROWS);
        TextFieldWidget box = field(left + 82, top + H - 25, 180, "Spieler suchen...", search, v -> {
            search = v;
            page = 0;
            clearAndInit();   // Liste neu aufbauen ...
            focusSearch();    // ... und im Suchfeld weitertippen
        });
        searchBox = box;
        names.clear();
        entries.clear();
        for (int i = page * ROWS; i < Math.min(sorted.size(), (page + 1) * ROWS); i++) {
            String name = sorted.get(i), key = Config.key(name);
            int y = top + 52 + names.size() * 28;
            names.add(name);
            entries.add(all.get(name));
            Integer color = Config.data.players.get(key);
            button(left + 220, y, 66, color == null ? "§7Aus" : "§aAn", () -> {
                if (Config.data.players.remove(key) == null) Config.data.players.put(key, 0x40E0FF);
            });
            colorButton(left + 292, y, 78, color == null ? 0xFFFFFF : color,
                    picked -> Config.data.players.put(key, picked));
        }
        button(left + CW - 110, top + H - 26, 100, "Alle: " + (Config.data.glow ? "§aAn" : "§cAus"),
                () -> Config.data.glow = !Config.data.glow);
    }

    private void focusSearch() {
        if (searchBox != null) setFocused(searchBox);
    }

    private void colorButton(int x, int y, int w, int color, IntConsumer setter) {
        addDrawableChild(new FlatButton(x, y, w, 20, Text.literal("■ Farbe").withColor(color),
                () -> client.setScreen(new ColorScreen(this, color, setter))));
    }

    private void initHit() {
        button(left + 100, top + 56, 60, Config.data.hit ? "§aAn" : "§7Aus",
                () -> Config.data.hit = !Config.data.hit);
        colorButton(left + 166, top + 56, 204, Config.data.hitColor, c -> Config.data.hitColor = c);
        addDrawableChild(new NumberSlider(left + 100, top + 84, 270, "Stärke: ", "%", 10, 100,
                Config.data.hitStrength, v -> Config.data.hitStrength = v));
    }

    private void initParticles() {
        List<String> ids = Particles.search(particleSearch);
        pager(ids.size(), ROWS);
        itemIds.clear();
        for (int i = page * ROWS; i < Math.min(ids.size(), (page + 1) * ROWS); i++) {
            String id = ids.get(i);
            int y = top + 52 + itemIds.size() * 28;
            itemIds.add(id);
            addDrawableChild(new NumberSlider(left + 160, y, 180, "Größe: ", "%", 0, 400,
                    Config.data.particles.getOrDefault(id, 100), v -> {
                        if (v == 100) Config.data.particles.remove(id);
                        else Config.data.particles.put(id, v);
                    }));
            button(left + 346, y, 24, "§c↺", () -> Config.data.particles.remove(id));
        }
        TextFieldWidget box = field(left + 82, top + H - 25, 180, "Partikel suchen...", particleSearch, v -> {
            particleSearch = v;
            page = 0;
            clearAndInit();
            focusSearch();
        });
        searchBox = box;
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
            addDrawableChild(new SpeedSlider(left + 140, y, 200, id));
            if (!id.isEmpty()) button(left + 350, y, 20, "§cX", () -> Config.data.items.remove(id));
        }
        FlatButton add = button(left + CW - 150, top + H - 26, 140, "+ Item in der Hand", () -> {
            ItemStack held = client.player.getMainHandStack();
            Config.data.items.putIfAbsent(Registries.ITEM.getId(held.getItem()).toString(), Config.data.defaultSpeed);
        });
        add.active = client.player != null && !client.player.getMainHandStack().isEmpty();
    }

    private void toggle(int y, boolean on, Runnable action) {
        button(left + 100, top + y, 60, on ? "§aAn" : "§7Aus", action);
    }

    private void initKill() {
        toggle(56, Config.data.grave, () -> Config.data.grave = !Config.data.grave);
        addDrawableChild(new NumberSlider(left + 166, top + 56, 204, "Größe: ", "%", 50, 300,
                Config.data.graveSize, v -> Config.data.graveSize = v));
        toggle(84, Config.data.skulls, () -> Config.data.skulls = !Config.data.skulls);
        addDrawableChild(new NumberSlider(left + 166, top + 84, 204, "Anzahl: ", "", 1, 30,
                Config.data.skullCount, v -> Config.data.skullCount = v));
        toggle(112, Config.data.wave, () -> Config.data.wave = !Config.data.wave);
        colorButton(left + 166, top + 112, 204, Config.data.waveColor, c -> Config.data.waveColor = c);
        button(left + 100, top + 140, 270, Config.data.onlyPlayers ? "Nur Spieler" : "Alle Lebewesen",
                () -> Config.data.onlyPlayers = !Config.data.onlyPlayers);
        addDrawableChild(new FlatButton(left + 100, top + 180, 180, 20, Text.literal("Effekt testen"), () -> {
            Config.save();
            close();
            if (client.player != null) {
                Vec3d look = client.player.getRotationVector();
                double length = Math.max(0.01, Math.sqrt(look.x * look.x + look.z * look.z));
                KillEffects.spawn(client, new Vec3d(client.player.getX() + look.x / length * 4,
                        client.player.getY(), client.player.getZ() + look.z / length * 4));
            }
        }));
    }

    private void initTotem() {
        addDrawableChild(new NumberSlider(left + 100, top + 56, 270, "", "%", 10, 200,
                Config.data.totemSize, v -> Config.data.totemSize = v));
        addDrawableChild(new FlatButton(left + 100, top + 215, 180, 20, Text.literal("Im Spiel testen"), () -> {
            Config.save();
            close();
            client.gameRenderer.showFloatingItem(new ItemStack(Items.TOTEM_OF_UNDYING));
        }));
    }

    private static class NumberSlider extends FlatSlider {
        private final String prefix, suffix;
        private final int min, max;
        private final IntConsumer setter;

        NumberSlider(int x, int y, int w, String prefix, String suffix, int min, int max,
                     int current, IntConsumer setter) {
            super(x, y, w, (current - min) / (double) (max - min));
            this.prefix = prefix;
            this.suffix = suffix;
            this.min = min;
            this.max = max;
            this.setter = setter;
            updateMessage();
        }

        private int number() {
            return min + (int) Math.round(value * (max - min));
        }

        @Override
        protected void updateMessage() {
            setMessage(Text.literal(number() == 0 ? "§cAus" : prefix + number() + suffix));
        }

        @Override
        protected void applyValue() {
            setter.accept(number());
        }
    }

    private static class SpeedSlider extends FlatSlider {
        private final String id;

        SpeedSlider(int x, int y, int w, String id) {
            super(x, y, w,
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

    private static int inset(int row, int r) {
        double d = r - row - 0.5;
        return r - (int) Math.round(Math.sqrt(r * r - d * d));
    }

    static void round(DrawContext ctx, int x1, int y1, int x2, int y2, int r, int color) {
        for (int i = 0; i < r; i++) {
            int in = inset(i, r);
            ctx.fill(x1 + in, y1 + i, x2 - in, y1 + i + 1, color);
            ctx.fill(x1 + in, y2 - i - 1, x2 - in, y2 - i, color);
        }
        ctx.fill(x1, y1 + r, x2, y2 - r, color);
    }

    private static int mix(int a, int b, float t) {
        int out = 0;
        for (int shift = 0; shift <= 24; shift += 8) {
            int x = a >>> shift & 255, y = b >>> shift & 255;
            out |= (int) (x + (y - x) * t) << shift;
        }
        return out;
    }

    // Kopfzeile mit runden oberen Ecken
    private void header(DrawContext ctx, int from, int to) {
        for (int y = 0; y < 22; y++) {
            int in = y < R ? inset(y, R) : 0;
            ctx.fill(left + in, top + y, left + W - in, top + y + 1, mix(from, to, y / 21f));
        }
    }

    private void drawPanel(DrawContext ctx, int border, int background, int headerTop, int headerBottom) {
        round(ctx, left - 2, top - 2, left + W + 2, top + H + 2, R + 2, border);
        round(ctx, left, top, left + W, top + H, R, background);
        header(ctx, headerTop, headerBottom);
    }

    private void line2(DrawContext ctx, int y, int height, int color) {
        for (int i = y; i < Math.min(y + height, H); i++) {
            int in = i >= H - R ? inset(H - 1 - i, R) : 0;
            ctx.fill(left + in, top + i, left + W - in, top + i + 1, color);
        }
    }

    private void drawWood(DrawContext ctx) {
        drawPanel(ctx, 0xFF3B2412, 0xFF7A5230, 0xFF5C3A1E, 0xFF4A2E17);
        for (int y = 22, row = 0; y < H; y += 20, row++) {
            line2(ctx, y, 2, 0xFF4A2E17);      // Fuge
            line2(ctx, y + 8, 1, 0x30000000);  // Maserung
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
        int r = R + 3;
        for (int x = 0; x < W + 6; x += 1) {
            int edge = Math.min(x, W + 5 - x);
            int in = edge < r ? inset(edge, r) : 0;
            ctx.fill(left - 3 + x, top - 3 + in, left - 2 + x, top + H + 3 - in, rainbow(x / (float) (W + 6)));
        }
        round(ctx, left, top, left + W, top + H, R, 0xFF101014);
        for (int x = 0; x < W; x += 3) {
            ctx.fill(left + x, top + 21, left + Math.min(x + 3, W), top + 23, rainbow(x / (float) W));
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
        round(ctx, left + R - 4, top - 5, left + W - R + 4, top, 2, 0xFFFFFFFF); // Schneehaube
        for (int x = R; x < W - R - 6; x += 14) {
            ctx.fill(left + x, top, left + x + 6, top + 1 + (x * 7) % 5, 0xFFFFFFFF); // Eiszapfen
        }
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.renderBackground(ctx, mouseX, mouseY, delta);
        left -= SIDE;
        switch (theme()) {
            case 1 -> drawWood(ctx);
            case 2 -> drawRainbow(ctx);
            case 3 -> drawWinter(ctx);
            default -> drawPanel(ctx, ACCENT, 0xFF121019, 0xFF4C1D95, 0xFF1E1B4B);
        }
        round(ctx, left + 3, top + 25, left + SIDE, top + H - 4, 6, 0x50000000);
        left += SIDE;
        for (int i = 0; (tab < 2 || tab == 8) && i < ROWS; i++) {
            round(ctx, left + 8, top + 50 + i * 28, left + CW - 8, top + 74 + i * 28, 6, 0x30FFFFFF);
        }
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(textRenderer, "§lFloopys Mod", left - SIDE + W / 2, top + 7, 0xFFFFFFFF);
        line(ctx, "§l" + TABS[tab], 12, 34, 0xFFFFFFFF);
        if (tab == 7) {
            line(ctx, "Hit Color", 12, 62, 0xFFFFFFFF);
            line(ctx, "Vorschau", 12, 120, 0xFFAAAAAA);
            int alpha = Config.data.hit ? Config.data.hitStrength * 255 / 100 : 0;
            round(ctx, left + 160, top + 120, left + 220, top + 180, 8, 0xFFC69C7B);
            round(ctx, left + 160, top + 120, left + 220, top + 180, 8, alpha << 24 | Config.data.hitColor);
        } else if (tab == 8) {
            for (int i = 0; i < itemIds.size(); i++) {
                line(ctx, textRenderer.trimToWidth(Particles.label(itemIds.get(i)), 144), 12, 58 + i * 28,
                        0xFFFFFFFF);
            }
            if (itemIds.isEmpty()) line(ctx, "Nichts gefunden", 12, 58, 0xFFAAAAAA);
        } else if (tab == 5) {
            line(ctx, "Grabstein", 12, 62, 0xFFFFFFFF);
            line(ctx, "Totenköpfe", 12, 90, 0xFFFFFFFF);
            line(ctx, "Shockwave", 12, 118, 0xFFFFFFFF);
            line(ctx, "Auslösen bei", 12, 146, 0xFFFFFFFF);
        } else if (tab == 6) {
            line(ctx, "Totem-Größe", 12, 62, 0xFFFFFFFF);
            line(ctx, "Vorschau", 12, 90, 0xFFAAAAAA);
            float s = 6f * Config.data.totemSize / 100f;
            ctx.getMatrices().pushMatrix();
            ctx.getMatrices().translate(left + W / 2f, top + 150f);
            ctx.getMatrices().scale(s, s);
            ctx.drawItem(new ItemStack(Items.TOTEM_OF_UNDYING), -8, -8);
            ctx.getMatrices().popMatrix();
        } else if (tab == 2) {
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
            if (names.isEmpty()) line(ctx, "Kein Spieler gefunden", 34, 58, 0xFFAAAAAA);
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
