package com.glow;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;

public final class Config {
    public static final Map<String, Boolean> MODS = new LinkedHashMap<>();
    public static final Map<String, String> CATEGORY = new LinkedHashMap<>();
    public static final Map<String, int[]> POS = new LinkedHashMap<>();
    public static final List<String> WAYPOINTS = new ArrayList<>();
    public static final String[] THEMES = {"Purple", "Blue", "Gold", "Red"};
    private static final int[] ACCENTS = {0xFF8B2CF5, 0xFF2C7BF5, 0xFFC99400, 0xFFE0355F};
    public static int theme;
    public static boolean dim = true, hudBackground;
    public static int zoom = 4;
    public static int textColor;
    public static String cape = "", particle = "", emote = "";
    /** What was unlocked in the Glow Launcher, separated by commas. */
    public static String owned = "";
    public static final int[] COLORS = {0xFFFFFFFF, 0xFFC78BFF, 0xFF7DF9FF, 0xFFFFD54A};
    public static final String[] COLOR_NAMES = {"White", "Purple", "Cyan", "Gold"};
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("glowclient.properties");

    static {
        add("FPS", "HUD", true, 4, 4);
        add("CPS", "Combat", true, 4, 16);
        add("Coordinates", "HUD", true, 4, 28);
        add("Keystrokes", "HUD", true, 4, 44);
        add("Armor Status", "Combat", true, 4, 116);
        add("Potion Effects", "HUD", true, 100, 4);
        add("Compass", "HUD", true, 180, 4);
        add("Waypoints", "Utility", true, 4, 188);
        add("Zoom", "Render", true);
        add("Fullbright", "Render", false);
        add("Crosshair", "Render", false);
        add("Toggle Sprint", "Movement", false);
        add("Toggle Sneak", "Movement", false);
    }

    private static void add(String name, String category, boolean on, int... pos) {
        MODS.put(name, on);
        CATEGORY.put(name, category);
        if (pos.length == 2) POS.put(name, pos);
    }

    public static boolean on(String name) { return MODS.get(name); }

    public static int accent() { return ACCENTS[theme]; }

    public static void load() {
        if (!Files.exists(FILE)) return;
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(FILE)) {
            p.load(r);
            MODS.replaceAll((k, v) -> Boolean.parseBoolean(p.getProperty(k, v.toString())));
            POS.forEach((k, v) -> {
                v[0] = Integer.parseInt(p.getProperty(k + ".x", "" + v[0]));
                v[1] = Integer.parseInt(p.getProperty(k + ".y", "" + v[1]));
            });
            theme = Math.floorMod(Integer.parseInt(p.getProperty("theme", "0")), THEMES.length);
            dim = Boolean.parseBoolean(p.getProperty("dim", "true"));
            hudBackground = Boolean.parseBoolean(p.getProperty("hudBackground", "false"));
            zoom = Math.max(2, Math.min(8, Integer.parseInt(p.getProperty("zoom", "4"))));
            textColor = Math.floorMod(Integer.parseInt(p.getProperty("textColor", "0")), COLORS.length);
            cape = p.getProperty("cape", "").replaceAll("[^a-z_]", "");
            particle = p.getProperty("particle", "").replaceAll("[^a-z_]", "");
            emote = p.getProperty("emote", "").replaceAll("[^a-z_]", "");
            owned = p.getProperty("owned", "").replaceAll("[^a-z_,]", "");
            for (int i = 0; p.containsKey("waypoint." + i); i++) WAYPOINTS.add(p.getProperty("waypoint." + i));
        } catch (IOException | NumberFormatException e) {
            System.err.println("Glow Client could not load settings: " + e);
        }
    }

    /** Re-reads what the launcher changed while the game was running. */
    public static void loadCosmetics() {
        if (!Files.exists(FILE)) return;
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(FILE)) {
            p.load(r);
            cape = p.getProperty("cape", "").replaceAll("[^a-z_]", "");
            particle = p.getProperty("particle", "").replaceAll("[^a-z_]", "");
            emote = p.getProperty("emote", "").replaceAll("[^a-z_]", "");
            owned = p.getProperty("owned", "").replaceAll("[^a-z_,]", "");
        } catch (IOException e) {
            System.err.println("Glow Client could not load cosmetics: " + e);
        }
    }

    /** Only the launcher unlocks things, so keep its newest list when saving. */
    private static void keepOwned() {
        if (!Files.exists(FILE)) return;
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(FILE)) {
            p.load(r);
            owned = p.getProperty("owned", owned).replaceAll("[^a-z_,]", "");
        } catch (IOException e) {
            System.err.println("Glow Client could not load cosmetics: " + e);
        }
    }

    public static void save() {
        keepOwned();
        Properties p = new Properties();
        MODS.forEach((k, v) -> p.setProperty(k, v.toString()));
        POS.forEach((k, v) -> {
            p.setProperty(k + ".x", "" + v[0]);
            p.setProperty(k + ".y", "" + v[1]);
        });
        p.setProperty("theme", "" + theme);
        p.setProperty("dim", "" + dim);
        p.setProperty("hudBackground", "" + hudBackground);
        p.setProperty("zoom", "" + zoom);
        p.setProperty("textColor", "" + textColor);
        p.setProperty("cape", cape);
        p.setProperty("particle", particle);
        p.setProperty("emote", emote);
        p.setProperty("owned", owned);
        for (int i = 0; i < WAYPOINTS.size(); i++) p.setProperty("waypoint." + i, WAYPOINTS.get(i));
        try (Writer w = Files.newBufferedWriter(FILE)) {
            p.store(w, "Glow Client");
        } catch (IOException e) {
            System.err.println("Glow Client could not save: " + e);
        }
    }
}
