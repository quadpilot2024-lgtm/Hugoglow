package de.hugoglow;

import com.google.gson.Gson;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class Config {
    public static class Entry {
        public String note = "";
        public String amount = "0"; // Ausgaben sind negativ
        public String date = "";
    }

    public static class Data {
        public List<Entry> money = new ArrayList<>();
        public boolean glow = true;
        public int theme = 0;
        public boolean grave = true, skulls = true, wave = true, onlyPlayers = true;
        public int graveSize = 100, skullCount = 8, waveColor = 0x40E0FF, totemSize = 100;
        public boolean hit = true;
        public int hitColor = 0xFF0000, hitStrength = 30;
        public Map<String, Integer> particles = new HashMap<>(); // ID -> Prozent, 0 = aus
        public Map<String, Integer> players = new HashMap<>(); // Name -> RGB
        public int defaultSpeed = 100;                        // Prozent
        public Map<String, Integer> items = new HashMap<>();  // Item-ID -> Prozent
    }

    public static Data data = new Data();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("hugoglow.json");

    public static String key(String name) {
        return name.toLowerCase(Locale.ROOT);
    }

    public static void load() {
        try {
            if (Files.exists(FILE)) {
                Data d = new Gson().fromJson(Files.readString(FILE), Data.class);
                if (d != null) data = d;
            }
        } catch (Exception e) {
            System.err.println("[HugoGlow] Config konnte nicht geladen werden: " + e);
        }
    }

    public static void save() {
        try {
            Files.writeString(FILE, new Gson().toJson(data));
        } catch (Exception e) {
            System.err.println("[HugoGlow] Config konnte nicht gespeichert werden: " + e);
        }
    }
}
