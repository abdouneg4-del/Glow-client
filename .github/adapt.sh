#!/bin/bash
# Adjusts the source for the Minecraft version in $1
set -e
sed -i "s/@MC@/$1/" src/main/resources/fabric.mod.json
case $1 in
  1.20|1.20.[1-4])
    # these versions run on Java 17
    sed -i 's/options.release = 21/options.release = 17/' build.gradle
    sed -i 's/JAVA_21/JAVA_17/' src/main/resources/glowclient.mixins.json
    sed -i 's/">=21"/">=17"/' src/main/resources/fabric.mod.json ;;
esac
case $1 in 1.20*) exit 0 ;; esac
patch=${1#1.21}; patch=${patch#.}; patch=${patch:-0}
src=src/main/java/com/glow
if [ "$patch" -ge 2 ]; then
  sed -i 's/CallbackInfoReturnable<Double>/CallbackInfoReturnable<Float>/; s|/ 4.0)|/ 4.0f)|' $src/mixin/GameRendererMixin.java
fi
if [ "$patch" -ge 9 ]; then
  sed -i 's/code, "Glow Client"));/code, CATEGORY));/' $src/GlowClient.java
  sed -i '/private static KeyBinding menuKey/i\    private static final KeyBinding.Category CATEGORY = KeyBinding.Category.create(net.minecraft.util.Identifier.of("glowclient", "main"));' $src/GlowClient.java
fi
# Glow capes: these versions share the same skin code
case $1 in
  1.21|1.21.[1-8])
    cp capes/java/CapeMixin.java $src/mixin/
    sed -i 's/"client": \["GameRendererMixin"\]/"client": ["GameRendererMixin", "CapeMixin"]/' src/main/resources/glowclient.mixins.json
    mkdir -p src/main/resources/assets/glowclient/textures/cape
    cp capes/textures/*.png src/main/resources/assets/glowclient/textures/cape/
    # emotes
    cp cosmetics/Emotes.java $src/
    if [ "$patch" -ge 2 ]; then cp cosmetics/EmoteMixinNew.java $src/mixin/EmoteMixin.java
    else cp cosmetics/EmoteMixinOld.java $src/mixin/EmoteMixin.java; fi
    if [ "$patch" -ge 5 ]; then sed -i 's/pivotY/originY/' $src/Emotes.java; fi
    sed -i 's/"CapeMixin"\]/"CapeMixin", "EmoteMixin"]/' src/main/resources/glowclient.mixins.json ;;
esac
