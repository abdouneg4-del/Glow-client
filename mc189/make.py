"""Builds the 1.8.9 sources: shared menu code from 1.x plus the files in mc189/java."""
import re
import shutil
from pathlib import Path

root = Path(__file__).resolve().parent.parent
here = root / "mc189"
java = here / "src/main/java/com/glow"
shutil.rmtree(java, ignore_errors=True)
shutil.copytree(here / "java", java)


def swap(text, old, new):
    assert old in text, old
    return text.replace(old, new)


def common(text):
    text = re.sub(r"import net\.minecraft\.client\.gui\.DrawContext;\n", "", text)
    text = re.sub(r"\bctx\.fill\(", "ctx.rect(", text)
    text = re.sub(r"\bc\.fill\(", "c.rect(", text)
    return text.replace("ctx.fillGradient(", "ctx.gradient(")


config = (root / "src/main/java/com/glow/Config.java").read_text()
(java / "Config.java").write_text(config)

icons = common((root / "src/main/java/com/glow/Icons.java").read_text())
icons = swap(icons, "Map.ofEntries(", "entries(")
icons = icons.replace("Map.entry(", "new String[] {")
icons = re.sub(r'(new String\[\] \{"[^"]*", "[^"]*")\)', r"\1}", icons)
icons = swap(icons, "    public static void draw(", """    private static Map<String, String> entries(String[]... pairs) {
        Map<String, String> map = new java.util.HashMap<>();
        for (String[] p : pairs) map.put(p[0], p[1]);
        return map;
    }

    public static void draw(""")
(java / "Icons.java").write_text(icons)

for name in ("MenuScreen", "GlowTitleScreen"):
    t = common((root / f"src/main/java/com/glow/{name}.java").read_text())
    t = re.sub(r"\n    // Both signatures[^\n]*\n    public void renderBackground[^\n]*\n\n    public void renderBackground[^\n]*\n", "\n", t)
    t = t.replace("import net.minecraft.text.Text;\n", "")
    t = t.replace("screen.option.OptionsScreen", "screen.SettingsScreen").replace("new OptionsScreen(", "new SettingsScreen(")
    t = swap(t, f'public {name}() {{ super(Text.literal("Glow Client")); }}', f"public {name}() {{ super(); }}")
    t = t.replace("textRenderer.getWidth", "textRenderer.getStringWidth")
    t = swap(t, "public void render(DrawContext context, int mouseX, int mouseY, float delta) {",
             "public void render(int mouseX, int mouseY, float delta) {\n        DrawContext context = new DrawContext();")
    if name == "GlowTitleScreen":
        t = swap(t, "super.render(context, mouseX, mouseY, delta);", "super.render(mouseX, mouseY, delta);")
        # Escape must not close the start screen
        t = swap(t, "    @Override\n    public boolean shouldCloseOnEsc() { return false; }",
                 "    @Override\n    protected void keyPressed(char c, int code) { }")
    else:
        t = swap(t, "super.render(context, mouseX, mouseY, delta);",
                 "super.render(mouseX, mouseY, delta);\n        if (field.isVisible()) field.render();")
        t = swap(t, "    @Override\n    protected void init() {", "    @Override\n    public void init() {")
        t = re.sub(r"field = new TextFieldWidget\(textRenderer, ([^\n]*), Text\.literal\(\"Search\"\)\);",
                   r"field = new TextFieldWidget(0, textRenderer, \1);", t)
        t = swap(t, "field.setDrawsBackground(false);", "field.setHasBorder(false);")
        t = swap(t, "        field.setChangedListener(s -> page = 0);\n", "")
        t = swap(t, "        addDrawableChild(field);\n", "        field.setFocused(true);\n")
        t = re.sub(r"field\.visible = ([^;]+);", r"field.setVisible(\1);", t)
        t = t.replace("field.getText().isBlank()", "field.getText().trim().isEmpty()")
        t = t.replace("List.of(", "java.util.Arrays.asList(")
        t = t.replace("for (var e : Config.POS.entrySet())", "for (java.util.Map.Entry<String, int[]> e : Config.POS.entrySet())")
        t = re.sub(r"boolean inChip = switch \(chip\) \{.*?\n            \};",
                   'boolean inChip = chip.equals("NEW") ? NEW.contains(n)\n                    : chip.equals("HUD") ? Config.POS.containsKey(n)\n                    : !chip.equals("MECHANIC") || !Config.POS.containsKey(n);',
                   t, flags=re.S)
        t = t.replace("close();", "client.setScreen(null);")
        t = swap(t, "public boolean shouldPause()", "public boolean shouldPauseGame()")
        # 1.8.9 options are plain numbers and the world has no dimension key
        t = t.replace("client.options.getMaxFps().getValue()", "client.options.maxFramerate")
        t = re.sub(r"client\.options\.getMaxFps\(\)\.setValue\(([^;]+)\);", r"client.options.maxFramerate = \1;", t)
        t = t.replace("client.options.getViewDistance().getValue()", "client.options.viewDistance")
        t = re.sub(r"client\.options\.getViewDistance\(\)\.setValue\(([^;]+)\);", r"client.options.viewDistance = \1;", t)
        t = swap(t, "client.world.getRegistryKey().getValue()", "client.player.dimension")
        for axis in "XYZ":
            t = t.replace(f"client.player.getBlock{axis}()", f"(int) Math.floor(client.player.{axis.lower()})")
        t = swap(t, "    @Override\n    public void removed()", """    @Override
    protected void keyPressed(char c, int code) {
        if (code != 1 && field.isVisible() && field.keyPressed(c, code)) {
            page = 0;
            return;
        }
        super.keyPressed(c, code);
    }

    @Override
    public void removed()""")
    (java / f"{name}.java").write_text(t)
