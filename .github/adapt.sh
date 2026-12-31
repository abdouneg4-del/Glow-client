#!/bin/bash
# Adjusts the source for the Minecraft version in $1
set -e
patch=${1#1.21}; patch=${patch#.}; patch=${patch:-0}
src=src/main/java/com/glow
sed -i "s/@MC@/$1/" src/main/resources/fabric.mod.json
if [ "$patch" -ge 2 ]; then
  sed -i 's/CallbackInfoReturnable<Double>/CallbackInfoReturnable<Float>/; s|/ 4.0)|/ 4.0f)|' $src/mixin/GameRendererMixin.java
fi
if [ "$patch" -ge 9 ]; then
  sed -i 's/code, "Glow Client"));/code, CATEGORY));/' $src/GlowClient.java
  sed -i '/private static KeyBinding menuKey/i\    private static final KeyBinding.Category CATEGORY = KeyBinding.Category.create(net.minecraft.util.Identifier.of("glowclient", "main"));' $src/GlowClient.java
fi
