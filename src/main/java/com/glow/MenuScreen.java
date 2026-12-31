package com.glow;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

/**
 * Everything is drawn by hand and clicks are read in render(), so the same
 * code works on every supported Minecraft version.
 */
public class MenuScreen extends Screen {
    private static final int W = 392, H = 206, PANEL = 0xF5120B22, CARD = 0xFF1A102E, BAR = 0xFF261942,
            LINE = 0xFF443066, TEXT = 0xFFE9DDFF, DIM = 0xFF9C88C4;
    private static final String[] TABS = {"MODS", "SETTINGS", "WAYPOINTS"};
    private static final String[] SIDE = {"All", "Movement", "Combat", "Render", "Utility", "Misc"};
    private static final String[] SIDE_ICONS = {"Keystrokes", "Toggle Sprint", "Armor Status", "Zoom", "Compass", "Fullbright"};
    private static final String[] CHIPS = {"ALL", "NEW", "HUD", "MECHANIC"};
    private static final String[] ORDER = {"FPS", "CPS", "Toggle Sprint", "Zoom", "Armor Status", "Keystrokes",
            "Crosshair", "Compass", "Potion Effects", "Fullbright", "Coordinates", "Waypoints", "Toggle Sneak"};
    private static final List<String> NEW = List.of("CPS", "Armor Status", "Potion Effects", "Compass",
            "Waypoints", "Crosshair", "Toggle Sneak");
    private int tab, page;
    private String category = "All", chip = "ALL", options, dragging;
    private int dragX, dragY;
    private boolean editing, wasDown = true, clicked;
    private TextFieldWidget field;
    private DrawContext ctx;
    private int mx, my;

    public MenuScreen() { super(Text.literal("Glow Client")); }

    @Override
    protected void init() {
        String old = field == null ? "" : field.getText();
        field = new TextFieldWidget(textRenderer, (width - W) / 2 + 318, (height - H) / 2 + 32, 64, 10, Text.literal("Search"));
        field.setDrawsBackground(false);
        field.setText(old);
        field.setChangedListener(s -> page = 0);
        field.visible = !editing && (tab == 0 && options == null || tab == 2);
        addDrawableChild(field);
    }

    // Both signatures, so the vanilla background is off on old and new versions.
    public void renderBackground(DrawContext c) { }

    public void renderBackground(DrawContext c, int x, int y, float delta) { }

    private boolean over(int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private boolean click(int x, int y, int w, int h) {
        if (!clicked || !over(x, y, w, h)) return false;
        clicked = false;
        return true;
    }

    /** A rectangle with rounded corners. */
    private void round(int x, int y, int w, int h, int color) {
        ctx.fill(x + 2, y, x + w - 2, y + 1, color);
        ctx.fill(x + 1, y + 1, x + w - 1, y + 2, color);
        ctx.fill(x, y + 2, x + w, y + h - 2, color);
        ctx.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, color);
        ctx.fill(x + 2, y + h - 1, x + w - 2, y + h, color);
    }

    private void box(int x, int y, int w, int h, int fill, int border) {
        round(x, y, w, h, border);
        round(x + 1, y + 1, w - 2, h - 2, fill);
    }

    private void glow(int x, int y, int w, int h, int fill) {
        int soft = Config.accent() & 0xFFFFFF;
        round(x - 2, y - 2, w + 4, h + 4, soft | 0x30000000);
        round(x - 1, y - 1, w + 2, h + 2, soft | 0x60000000);
        box(x, y, w, h, fill, 0xFFC184FF);
    }

    private void label(String s, int x, int y, int color) {
        ctx.drawTextWithShadow(textRenderer, s, x, y, color);
    }

    private void center(String s, int x, int y, int w, int h, int color) {
        label(s, x + (w - textRenderer.getWidth(s)) / 2, y + (h - 7) / 2, color);
    }

    private boolean button(String s, int x, int y, int w, int h, boolean active) {
        if (active) glow(x, y, w, h, Config.accent());
        else box(x, y, w, h, CARD, over(x, y, w, h) ? Config.accent() : LINE);
        center(s, x, y, w, h, active ? 0xFFFFFFFF : DIM);
        return click(x, y, w, h);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        ctx = context;
        mx = mouseX;
        my = mouseY;
        boolean down = Hud.mouse(0);
        clicked = down && !wasDown;
        wasDown = down;

        if (editing) {
            editHud(down);
        } else {
            menu();
        }
        super.render(context, mouseX, mouseY, delta);
    }

    private void editHud(boolean down) {
        ctx.fill(0, 0, width, height, 0x60000000);
        for (var e : Config.POS.entrySet()) {
            int[] p = e.getValue(), s = Hud.size(e.getKey());
            if (!Config.on(e.getKey())) continue;
            ctx.fill(p[0] - 1, p[1] - 1, p[0] + s[0] + 1, p[1] + s[1] + 1, 0x808B2CF5);
            ctx.drawTextWithShadow(textRenderer, e.getKey(), p[0] + 1, p[1] + 1, 0xFFFFFFFF);
            if (clicked && over(p[0], p[1], s[0], s[1])) {
                clicked = false;
                dragging = e.getKey();
                dragX = mx - p[0];
                dragY = my - p[1];
            }
        }
        if (dragging != null && down) {
            int[] p = Config.POS.get(dragging);
            p[0] = Math.max(0, Math.min(width - 10, mx - dragX));
            p[1] = Math.max(0, Math.min(height - 10, my - dragY));
        } else {
            dragging = null;
        }
        if (button("Done", width / 2 - 40, height / 2 - 10, 80, 20, true)) {
            editing = false;
            field.visible = tab == 0 && options == null || tab == 2;
            Config.save();
        }
    }

    private void show(int newTab) {
        tab = newTab;
        page = 0;
        options = null;
        field.setText("");
        field.visible = tab != 1;
    }

    private void menu() {
        int x = (width - W) / 2, y = (height - H) / 2;
        if (Config.dim) ctx.fill(0, 0, width, height, 0x80080414);
        box(x - 1, y - 1, W + 2, H + 2, PANEL, LINE);
        ctx.fill(x, y + 23, x + W, y + 24, LINE);
        ctx.fill(x + 76, y + 24, x + 77, y + H, LINE);

        // crescent moon and sparkle
        int[][] moon = {{5, 9}, {3, 8}, {2, 6}, {1, 5}, {0, 5}, {0, 5}, {0, 6}, {1, 8}, {1, 12}, {2, 13}, {3, 12}, {5, 10}};
        for (int i = 0; i < moon.length; i++)
            ctx.fill(x + 8 + moon[i][0], y + 6 + i, x + 8 + moon[i][1], y + 7 + i, 0xFFB56CFF);
        ctx.fill(x + 21, y + 6, x + 22, y + 11, 0xFFD9B3FF);
        ctx.fill(x + 19, y + 8, x + 24, y + 9, 0xFFD9B3FF);
        label("Glow", x + 34, y + 8, 0xFFC06BFF);
        label("Client", x + 34 + textRenderer.getWidth("Glow "), y + 8, TEXT);

        int[] tx = {118, 176, 240}, tw = {52, 58, 64};
        for (int i = 0; i < TABS.length; i++)
            if (button(TABS[i], x + tx[i], y + 5, tw[i], 14, tab == i)) show(i);
        if (button("x", x + W - 18, y + 5, 14, 14, false)) {
            close();
            return;
        }

        for (int i = 0; i < SIDE.length; i++) {
            int sy = y + 29 + i * 15;
            boolean active = tab == 0 && category.equals(SIDE[i]);
            if (active) glow(x + 3, sy, 70, 13, 0xFF3A1470);
            else if (over(x + 3, sy, 70, 13)) round(x + 3, sy, 70, 13, BAR);
            Icons.draw(ctx, SIDE_ICONS[i], x + 7, sy + 1, 1, TEXT);
            label(SIDE[i], x + 23, sy + 3, active ? 0xFFFFFFFF : DIM);
            if (click(x + 3, sy, 70, 13)) {
                show(0);
                category = SIDE[i];
            }
        }
        if (button("Reset HUD", x + 4, y + 171, 69, 13, false)) resetHud();
        boolean edit = over(x + 4, y + 188, 69, 13);
        glow(x + 4, y + 188, 69, 13, edit ? Config.accent() : 0xFF2A1052);
        center("Edit HUD", x + 4, y + 188, 69, 13, 0xFFFFFFFF);
        if (click(x + 4, y + 188, 69, 13)) {
            editing = true;
            field.visible = false;
        }

        if (tab == 1) settings(x, y);
        else if (tab == 2) waypoints(x, y);
        else if (options != null) options(x, y);
        else mods(x, y);
    }

    private static String sideOf(String mod) {
        String c = Config.CATEGORY.get(mod);
        return c.equals("HUD") ? "Misc" : c;
    }

    private void searchBox(int x, int y, String hint) {
        box(x + 303, y + 29, 83, 14, CARD, LINE);
        Icons.draw(ctx, "Zoom", x + 305, y + 30, 1, DIM);
        if (field.getText().isEmpty()) label(hint, x + 318, y + 32, DIM);
    }

    private void mods(int x, int y) {
        int[] cx0 = {81, 112, 143, 174}, cw = {28, 28, 28, 56};
        for (int i = 0; i < CHIPS.length; i++) {
            if (button(CHIPS[i], x + cx0[i], y + 29, cw[i], 14, chip.equals(CHIPS[i]))) {
                chip = CHIPS[i];
                page = 0;
            }
        }
        searchBox(x, y, "Search...");

        String query = field.getText().toLowerCase();
        List<String> list = new ArrayList<>();
        for (String n : ORDER) {
            boolean inChip = switch (chip) {
                case "NEW" -> NEW.contains(n);
                case "HUD" -> Config.POS.containsKey(n);
                case "MECHANIC" -> !Config.POS.containsKey(n);
                default -> true;
            };
            if (inChip && (category.equals("All") || sideOf(n).equals(category)) && n.toLowerCase().contains(query)) list.add(n);
        }
        int pages = Math.max(1, (list.size() + 5) / 6);
        page = Math.min(page, pages - 1);
        for (int i = page * 6; i < Math.min(list.size(), page * 6 + 6); i++) {
            String n = list.get(i);
            int cx = x + 81 + (i % 3) * 104, cy = y + 47 + ((i % 6) / 3) * 77;
            boolean on = Config.on(n);
            box(cx, cy, 97, 74, CARD, over(cx, cy, 97, 74) ? Config.accent() : LINE);
            Icons.draw(ctx, n, cx + 37, cy + 6, 2, 0xFFA855F7);
            center(n, cx, cy + 32, 97, 11, TEXT);

            ctx.fill(cx + 1, cy + 45, cx + 96, cy + 57, BAR);
            ctx.fill(cx + 76, cy + 45, cx + 77, cy + 57, LINE);
            center("OPTIONS", cx, cy + 45, 76, 12, over(cx, cy + 45, 76, 12) ? 0xFFFFFFFF : DIM);
            gear(cx + 83, cy + 47);

            int color = on ? Config.accent() : 0xFF8F1D46;
            box(cx + 1, cy + 59, 95, 14, color, on ? 0xFFC184FF : 0xFFFF4D7D);
            String state = on ? "ENABLED" : "DISABLED";
            int sx = cx + (97 - textRenderer.getWidth(state) - 12) / 2;
            label(state, sx, cy + 62, 0xFFFFFFFF);
            mark(sx + textRenderer.getWidth(state) + 4, cy + 63, on);

            if (click(cx, cy + 45, 97, 12)) {
                options = n;
                field.visible = false;
            }
            if (click(cx, cy + 59, 97, 14)) {
                Config.MODS.put(n, !on);
                Config.save();
            }
        }
        if (pages > 1) {
            if (button("<", x + 236, y + 29, 14, 14, false)) page = (page + pages - 1) % pages;
            center((page + 1) + "/" + pages, x + 251, y + 29, 36, 14, TEXT);
            if (button(">", x + 288, y + 29, 12, 14, false)) page = (page + 1) % pages;
        }
    }

    private void gear(int x, int y) {
        ctx.fill(x + 3, y, x + 5, y + 8, TEXT);
        ctx.fill(x, y + 3, x + 8, y + 5, TEXT);
        ctx.fill(x + 1, y + 1, x + 7, y + 7, TEXT);
        ctx.fill(x + 3, y + 3, x + 5, y + 5, BAR);
    }

    private void mark(int x, int y, boolean tick) {
        for (int i = 0; i < 5; i++) {
            if (tick) {
                int dy = i < 2 ? 2 + i : 5 - i;
                ctx.fill(x + i + (i > 1 ? 1 : 0), y + dy, x + i + (i > 1 ? 1 : 0) + 2, y + dy + 2, 0xFFFFFFFF);
            } else {
                ctx.fill(x + i, y + i, x + i + 2, y + i + 1, 0xFFFFFFFF);
                ctx.fill(x + i, y + 4 - i, x + i + 2, y + 5 - i, 0xFFFFFFFF);
            }
        }
    }

    private void panel(String title, int x, int y, int w, int h) {
        box(x, y, w, h, CARD, LINE);
        label(title, x + 6, y + 6, TEXT);
        ctx.fill(x + 1, y + 18, x + w - 1, y + 19, LINE);
    }

    private boolean toggle(String s, int x, int y, int w, boolean on) {
        label(s, x, y + 1, TEXT);
        int tx = x + w - 20;
        round(tx, y, 20, 10, on ? Config.accent() : LINE);
        round(on ? tx + 11 : tx + 1, y + 1, 8, 8, 0xFFFFFFFF);
        return click(x, y, w, 10);
    }

    private boolean choice(String s, String value, int x, int y, int w) {
        label(s, x, y + 3, TEXT);
        return button(value, x + w - 54, y, 54, 13, false);
    }

    private void options(int x, int y) {
        panel(options + " options", x + 82, y + 29, 304, 140);
        int ox = x + 90, oy = y + 54;
        if (Config.POS.containsKey(options)) {
            if (choice("Text color (all HUD)", Config.COLOR_NAMES[Config.textColor], ox, oy, 288))
                Config.textColor = (Config.textColor + 1) % Config.COLORS.length;
            if (toggle("Text background (all HUD)", ox, oy + 22, 288, Config.hudBackground))
                Config.hudBackground = !Config.hudBackground;
        } else if (options.equals("Zoom")) {
            if (choice("Zoom level", Config.zoom + "x", ox, oy, 288)) Config.zoom = Config.zoom >= 8 ? 2 : Config.zoom + 2;
        } else {
            label("This mod has no extra options.", ox, oy + 3, DIM);
        }
        if (button("Back", x + 82, y + 175, 60, 14, true)) {
            options = null;
            field.visible = true;
            Config.save();
        }
    }

    private void settings(int x, int y) {
        int left = x + 82, right = x + 237;
        panel("General Settings", left, y + 29, 149, 102);
        if (choice("Theme", Config.THEMES[Config.theme], left + 6, y + 52, 137))
            Config.theme = (Config.theme + 1) % Config.THEMES.length;
        if (toggle("Dim background", left + 6, y + 70, 137, Config.dim)) Config.dim = !Config.dim;
        if (toggle("Show FPS", left + 6, y + 85, 137, Config.on("FPS"))) Config.MODS.put("FPS", !Config.on("FPS"));
        if (toggle("Show Coords", left + 6, y + 100, 137, Config.on("Coordinates")))
            Config.MODS.put("Coordinates", !Config.on("Coordinates"));
        if (toggle("HUD background", left + 6, y + 115, 137, Config.hudBackground))
            Config.hudBackground = !Config.hudBackground;

        panel("Performance", left, y + 136, 149, 62);
        int fps = client.options.getMaxFps().getValue();
        if (choice("Max FPS", fps >= 260 ? "Unlimited" : "" + fps, left + 6, y + 159, 137))
            client.options.getMaxFps().setValue(fps >= 260 ? 60 : fps >= 240 ? 260 : fps >= 120 ? 240 : 120);
        int view = client.options.getViewDistance().getValue();
        if (choice("Render dist.", view + " ch", left + 6, y + 178, 137))
            client.options.getViewDistance().setValue(view >= 16 ? 4 : Math.min(16, view + 4));

        panel("Keybinds", right, y + 29, 149, 102);
        String[][] keys = {{"Open menu", "Right Shift"}, {"Zoom", "C"}, {"Fullscreen", "F11"}};
        for (int i = 0; i < keys.length; i++) {
            label(keys[i][0], right + 6, y + 55 + i * 19, TEXT);
            box(right + 75, y + 52 + i * 19, 68, 13, PANEL, LINE);
            center(keys[i][1], right + 75, y + 52 + i * 19, 68, 13, TEXT);
        }
        label("Rebind in Controls", right + 6, y + 114, DIM);

        panel("Other", right, y + 136, 149, 62);
        if (choice("HUD layout", "Reset", right + 6, y + 159, 137)) resetHud();
        label("Glow Client", right + 6, y + 182, DIM);
    }

    private void resetHud() {
        String[] names = Config.POS.keySet().toArray(new String[0]);
        for (int i = 0; i < names.length; i++) {
            Config.POS.get(names[i])[0] = 4 + (i / 4) * 116;
            Config.POS.get(names[i])[1] = 4 + (i % 4) * 70;
        }
        Config.save();
    }

    private void waypoints(int x, int y) {
        searchBox(x, y, "Name...");
        boolean add = over(x + 82, y + 29, 100, 14);
        glow(x + 82, y + 29, 100, 14, add ? Config.accent() : 0xFF3A1470);
        center("+ Add Waypoint", x + 82, y + 29, 100, 14, 0xFFFFFFFF);
        if (click(x + 82, y + 29, 100, 14) && client.player != null) {
            String name = field.getText().isBlank() ? "Waypoint " + (Config.WAYPOINTS.size() + 1) : field.getText().trim();
            Config.WAYPOINTS.add(client.world.getRegistryKey().getValue() + ";" + client.player.getBlockX() + ";"
                    + client.player.getBlockY() + ";" + client.player.getBlockZ() + ";" + name);
            field.setText("");
            Config.save();
        }
        int[] colors = {0xFFE9DDFF, 0xFF3B82F6, 0xFF34D399, 0xFFB14DFF, 0xFFFFC53D};
        int pages = Math.max(1, (Config.WAYPOINTS.size() + 5) / 6);
        page = Math.min(page, pages - 1);
        if (Config.WAYPOINTS.isEmpty()) label("No waypoints yet.", x + 88, y + 56, DIM);
        for (int i = page * 6; i < Math.min(Config.WAYPOINTS.size(), page * 6 + 6); i++) {
            String[] w = Config.WAYPOINTS.get(i).split(";", 5);
            int ry = y + 48 + (i - page * 6) * 23;
            box(x + 82, ry, 304, 20, CARD, LINE);
            for (int r = -3; r <= 3; r++)
                ctx.fill(x + 93 - 3 + Math.abs(r), ry + 10 + r, x + 93 + 4 - Math.abs(r), ry + 11 + r, colors[i % colors.length]);
            label(w[4], x + 103, ry + 6, TEXT);
            label("X:" + w[1] + " Y:" + w[2] + " Z:" + w[3], x + 225, ry + 6, DIM);
            if (button("x", x + 368, ry + 3, 14, 14, false)) {
                Config.WAYPOINTS.remove(i);
                Config.save();
                break;
            }
        }
        if (pages > 1 && button((page + 1) + "/" + pages + " >", x + 190, y + 29, 50, 14, false)) page = (page + 1) % pages;
    }

    @Override
    public void removed() { Config.save(); }

    @Override
    public boolean shouldPause() { return false; }
}
