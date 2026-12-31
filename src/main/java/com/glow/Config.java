package com.glow;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;

public final class Config {
    public static final Map<String, Boolean> MODS = new LinkedHashMap<>();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("glowclient.properties");

    static {
        for (String n : new String[] {"FPS", "Coordinates", "Keystrokes", "Zoom", "Fullbright", "Toggle Sprint"})
            MODS.put(n, !n.equals("Fullbright") && !n.equals("Toggle Sprint"));
    }

    public static boolean on(String name) { return MODS.get(name); }

    public static void load() {
        if (!Files.exists(FILE)) return;
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(FILE)) {
            p.load(r);
        } catch (IOException e) {
            return;
        }
        MODS.replaceAll((k, v) -> Boolean.parseBoolean(p.getProperty(k, v.toString())));
    }

    public static void save() {
        Properties p = new Properties();
        MODS.forEach((k, v) -> p.setProperty(k, v.toString()));
        try (Writer w = Files.newBufferedWriter(FILE)) {
            p.store(w, "Glow Client");
        } catch (IOException e) {
            System.err.println("Glow Client could not save: " + e);
        }
    }
}
