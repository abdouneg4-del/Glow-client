package com.glow;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Opened with B: the emotes, particles and capes you own from the Glow Launcher. */
public class CosmeticsScreen extends Screen {
    private static final String[] TABS = {"Emotes", "Particles", "Capes"};
    private static int tab;

    public CosmeticsScreen() {
        super(Text.literal("Glow Cosmetics"));
        Config.loadCosmetics();
    }

    /** Emotes and capes only work on these versions. */
    private static boolean fullSupport() {
        return FabricLoader.getInstance().getModContainer("minecraft")
                .map(m -> m.getMetadata().getVersion().getFriendlyString().matches("1\\.21(\\.[1-8])?"))
                .orElse(false);
    }

    @Override
    protected void init() {
        int x = width / 2 - 170, y = Math.max(4, height / 2 - 105);
        for (int i = 0; i < TABS.length; i++) {
            final int index = i;
            button((tab == i ? "> " : "") + TABS[i], x + i * 115, y, 110, () -> {
                tab = index;
                clearAndInit();
            });
        }
        if (tab != 1 && !fullSupport()) {
            note(TABS[tab] + " work on Minecraft 1.21 to 1.21.8", x, y + 30);
            return;
        }
        int count = 0;
        for (String id : Config.owned.split(",")) {
            // the launcher saves emotes as emote_x, particles as particle_x and capes as their name
            String key;
            if (tab == 0 && id.startsWith("emote_")) key = id.substring(6);
            else if (tab == 1 && id.startsWith("particle_")) key = id.substring(9);
            else if (tab == 2 && !id.isEmpty() && !id.startsWith("emote_") && !id.startsWith("particle_")) key = id;
            else continue;
            boolean on = key.equals(tab == 1 ? Config.particle : tab == 2 ? Config.cape : "");
            button((on ? "* " : "") + pretty(key), x + (count % 4) * 86, y + 28 + (count / 4) * 22, 82, () -> pick(key));
            count++;
        }
        if (count == 0) note("Nothing yet. Get some in the Glow Launcher store.", x, y + 30);
    }

    private void pick(String key) {
        if (tab == 0) {
            Config.emote = key;
            GlowClient.playEmote(client);
            close();
        } else {
            if (tab == 1) Config.particle = key.equals(Config.particle) ? "" : key;
            else Config.cape = key.equals(Config.cape) ? "" : key;
            clearAndInit();
        }
        Config.save();
    }

    private static String pretty(String key) {
        StringBuilder out = new StringBuilder();
        for (String word : key.split("_")) {
            if (!word.isEmpty()) out.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1)).append(' ');
        }
        return out.toString().trim();
    }

    private ButtonWidget button(String label, int x, int y, int w, Runnable action) {
        return addDrawableChild(ButtonWidget.builder(Text.literal(label), b -> action.run()).dimensions(x, y, w, 20).build());
    }

    private void note(String text, int x, int y) {
        button(text, x, y, 340, () -> { }).active = false;
    }

    @Override
    public boolean shouldPause() { return false; }
}
