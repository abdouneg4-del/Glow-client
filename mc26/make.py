"""Builds the 26.x sources from the 1.x sources. Usage: make.py <minecraft version>"""
import re
import shutil
import sys
from pathlib import Path

mc = sys.argv[1]
minor = int(mc.split(".")[1])
root = Path(__file__).resolve().parent.parent
here = root / "mc26"
java = here / "src/main/java/com/glow"
res = here / "src/main/resources"
(java / "mixin").mkdir(parents=True, exist_ok=True)
res.mkdir(parents=True, exist_ok=True)

for name in ("fabric.mod.json", "glowclient.mixins.json"):
    text = (root / "src/main/resources" / name).read_text()
    text = text.replace("@MC@", mc).replace('">=21"', '">=25"').replace("JAVA_21", "JAVA_25")
    (res / name).write_text(text)

RENAMES = [
    ("net.minecraft.client.MinecraftClient", "net.minecraft.client.Minecraft"),
    ("net.minecraft.client.gui.DrawContext", "net.minecraft.client.gui.GuiGraphicsExtractor"),
    ("net.minecraft.client.option.KeyBinding", "net.minecraft.client.KeyMapping"),
    ("net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen",
     "net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen"),
    ("net.minecraft.client.gui.screen.option.OptionsScreen", "net.minecraft.client.gui.screens.options.OptionsScreen"),
    ("net.minecraft.client.gui.screen.world.SelectWorldScreen",
     "net.minecraft.client.gui.screens.worldselection.SelectWorldScreen"),
    ("net.minecraft.client.gui.screen.Screen", "net.minecraft.client.gui.screens.Screen"),
    ("net.minecraft.client.gui.widget.TextFieldWidget", "net.minecraft.client.gui.components.EditBox"),
    ("net.minecraft.entity.EquipmentSlot", "net.minecraft.world.entity.EquipmentSlot"),
    ("net.minecraft.entity.effect.StatusEffectInstance", "net.minecraft.world.effect.MobEffectInstance"),
    ("net.minecraft.item.ItemStack", "net.minecraft.world.item.ItemStack"),
    ("net.minecraft.text.Text;", "net.minecraft.network.chat.Component;"),
    (r"\bMinecraftClient\b", "Minecraft"), (r"\bDrawContext\b", "GuiGraphicsExtractor"),
    (r"\bKeyBinding\b", "KeyMapping"), (r"\bMultiplayerScreen\b", "JoinMultiplayerScreen"),
    (r"\bTextFieldWidget\b", "EditBox"), (r"\bStatusEffectInstance\b", "MobEffectInstance"),
    (r"Text\.literal", "Component.literal"), (r"Text\.translatable", "Component.translatable"),
    (r"textRenderer\.getWidth", "font.width"), (r"\btextRenderer\b", "font"),
    (r"drawCenteredTextWithShadow", "centeredText"), (r"drawTextWithShadow", "text"), (r"drawItem", "item"),
    (r"getScaledWindowWidth", "guiWidth"), (r"getScaledWindowHeight", "guiHeight"),
    (r"mc\.currentScreen", "Compat.screen()"), (r"mc\.options\.hudHidden", "Compat.hudHidden()"),
    (r"mc\.world\b", "mc.level"), (r"client\.world\b", "minecraft.level"),
    (r"(?<![.\w])client\.setScreen\(", "Compat.setScreen("), (r"(?<![.\w])client\.scheduleStop", "minecraft.stop"),
    (r"(?<![.\w])client\.", "minecraft."),
    (r"getRegistryKey\(\)\.getValue\(\)", "dimension().identifier()"),
    (r"getYaw\(\)", "getYRot()"), (r"getEquippedStack", "getItemBySlot"), (r"isDamageable\(", "isDamageableItem("),
    (r"getDamage\(\)", "getDamageValue()"), (r"getStatusEffects", "getActiveEffects"),
    (r"getTranslationKey", "getDescriptionId"), (r"getCurrentFps", "getFps"),
    (r"forwardKey", "keyUp"), (r"leftKey", "keyLeft"), (r"backKey", "keyDown"), (r"rightKey", "keyRight"),
    (r"attackKey", "keyAttack"), (r"useKey", "keyUse"), (r"isPressed\(\)", "isDown()"),
    (r"getMaxFps\(\)\.getValue\(\)", "framerateLimit().get()"),
    (r"getMaxFps\(\)\.setValue", "framerateLimit().set"),
    (r"getViewDistance\(\)\.getValue\(\)", "renderDistance().get()"),
    (r"getViewDistance\(\)\.setValue", "renderDistance().set"),
    (r"addDrawableChild", "addRenderableWidget"), (r"setDrawsBackground", "setBordered"),
    (r"setChangedListener", "setResponder"), (r"\.getText\(\)(?!Color)", ".getValue()"), (r"\.setText\(", ".setValue("),
    (r"\bclose\(\);", "onClose();"), (r"shouldPause", "isPauseScreen"),
]

# 26.4 passes only the graphics object around; earlier 26.x also pass mouse and time
new_args = minor >= 4
MOUSE = """
    private boolean held;

    @Override
    public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) {
        held = true;
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent event) {
        held = false;
        return super.mouseReleased(event);
    }
"""

for name in ("Config", "Hud", "Icons", "MenuScreen", "GlowTitleScreen"):
    text = (root / f"src/main/java/com/glow/{name}.java").read_text()
    for old, new in RENAMES:
        text = re.sub(old, new, text)
    if name in ("MenuScreen", "GlowTitleScreen"):
        # drop the 1.x background methods, then add the 26.x one
        text = re.sub(r"\n    // Both signatures[^\n]*\n    public void renderBackground[^\n]*\n\n    public void renderBackground[^\n]*\n", "\n", text)
        extra = "" if new_args else ", int a, int b, float d"
        background = f"\n    @Override\n    public void extractBackground(GuiGraphicsExtractor g{extra}) {{ }}\n"
        text = re.sub(r"(\n    public (?:MenuScreen|GlowTitleScreen)\(\)[^\n]*\n)", lambda m: m.group(1) + MOUSE + background, text)
        signature = "public void render(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {"
        assert signature in text, name
        if new_args:
            text = text.replace(signature, "public void extractRenderState(GuiGraphicsExtractor context) {\n        int mouseX = context.mouseX(), mouseY = context.mouseY();")
            text = text.replace("super.render(context, mouseX, mouseY, delta);", "super.extractRenderState(context);")
        else:
            text = text.replace(signature, "public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {")
            text = text.replace("super.render(context, mouseX, mouseY, delta);", "super.extractRenderState(context, mouseX, mouseY, delta);")
        assert "Hud.mouse(0)" in text, name
        text = text.replace("Hud.mouse(0)", "held")
    if name == "Hud":
        start, end = text.index("    public static boolean mouse("), text.index("    /** Width and height")
        clicks = """    private static void countClicks(Minecraft mc) {
        long now = System.currentTimeMillis();
        boolean l = Compat.screen() == null && mc.options.keyAttack.isDown();
        boolean r = Compat.screen() == null && mc.options.keyUse.isDown();
        if (l && !leftWas) LEFT.add(now);
        if (r && !rightWas) RIGHT.add(now);
        leftWas = l;
        rightWas = r;
        while (!LEFT.isEmpty() && now - LEFT.peek() > 1000) LEFT.poll();
        while (!RIGHT.isEmpty() && now - RIGHT.peek() > 1000) RIGHT.poll();
    }

"""
        text = text[:start] + clicks + text[end:]
        text = text.replace("import org.lwjgl.glfw.GLFW;\n", "")
    text = re.sub(r"field\.visible = ([^;]+);", r"field.setVisible(\1);", text)
    if minor < 3:  # 26.1 and 26.2 also ask whether a world is open
        text = text.replace("new OptionsScreen(this, minecraft.options)", "new OptionsScreen(this, minecraft.options, false)")
    (java / f"{name}.java").write_text(text)

if minor >= 2:
    screen, set_screen, hidden = "mc.gui.screen()", "mc.gui.setScreen(s)", "mc.gui.hud.isHidden()"
else:
    screen, set_screen, hidden = "mc.screen", "mc.setScreen(s)", "mc.options.hideGui"
(java / "Compat.java").write_text(f"""package com.glow;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** The few calls that differ between 26.x versions. */
final class Compat {{
    static Screen screen() {{ Minecraft mc = Minecraft.getInstance(); return {screen}; }}
    static void setScreen(Screen s) {{ Minecraft mc = Minecraft.getInstance(); {set_screen}; }}
    static boolean hudHidden() {{ Minecraft mc = Minecraft.getInstance(); return {hidden}; }}
}}
""")

client = (here / "GlowClient.java").read_text()
client = client.replace("(HUD_ARGS)", "ctx" if new_args else "(ctx, delta)")
(java / "GlowClient.java").write_text(client)
shutil.copy(here / "GameRendererMixin.java", java / "mixin/GameRendererMixin.java")
