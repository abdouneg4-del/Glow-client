package com.glow;

import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.util.math.MathHelper;

/** Poses the player model for the chosen Glow emote. */
public class Emotes {
    private static void set(ModelPart part, float pitch, float yaw, float roll) {
        part.pitch = pitch;
        part.yaw = yaw;
        part.roll = roll;
    }

    public static void apply(BipedEntityModel<?> m, String emote, float t) {
        float s = MathHelper.sin(t * 0.5f);
        switch (emote) {
            case "wave" -> set(m.rightArm, 0, 0, 2.5f + s * 0.4f);
            case "dab" -> {
                set(m.rightArm, -1.7f, -0.9f, 0);
                set(m.leftArm, -0.3f, 0, -2.0f);
                set(m.head, 0.5f, -0.4f, 0);
            }
            case "dance" -> {
                set(m.rightArm, -2.4f + s * 0.6f, 0, 0.3f);
                set(m.leftArm, -2.4f - s * 0.6f, 0, -0.3f);
                set(m.rightLeg, 0, 0, Math.max(0, s) * 0.4f);
                set(m.leftLeg, 0, 0, Math.min(0, s) * 0.4f);
                m.head.roll = s * 0.25f;
            }
            case "sit" -> {
                set(m.rightLeg, -1.45f, 0.3f, 0);
                set(m.leftLeg, -1.45f, -0.3f, 0);
                set(m.rightArm, -0.6f, 0, 0);
                set(m.leftArm, -0.6f, 0, 0);
                for (ModelPart part : new ModelPart[] {m.head, m.body, m.rightArm, m.leftArm, m.rightLeg, m.leftLeg}) {
                    part.pivotY += 10;
                }
            }
            case "point" -> set(m.rightArm, -1.57f + m.head.pitch, m.head.yaw, 0);
            case "laugh" -> {
                set(m.rightArm, -0.9f, -0.6f, 0);
                set(m.leftArm, -0.9f, 0.6f, 0);
                m.head.pitch = -0.4f + MathHelper.sin(t * 1.6f) * 0.2f;
            }
            case "pose" -> {
                set(m.rightArm, -0.2f, 0, 2.3f);
                set(m.leftArm, 0.3f, 0, -0.7f);
                set(m.leftLeg, 0, 0, -0.2f);
                m.head.yaw = 0.4f;
            }
            case "flex" -> {
                set(m.rightArm, -0.2f, 0, 1.9f + s * 0.15f);
                set(m.leftArm, -0.2f, 0, -1.9f - s * 0.15f);
            }
            default -> { }
        }
    }
}
