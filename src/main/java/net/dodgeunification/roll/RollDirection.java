package net.dodgeunification.roll;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Direction of a roll relative to where the player is facing. */
public enum RollDirection {
    FORWARD("roll_forward"),
    BACKWARD("roll_back"),
    LEFT("roll_left"),
    RIGHT("roll_right");

    /** Animation name inside Bosses'Rise's animations/player/rolls.animation.json. */
    public final String bossesRiseAnimation;

    RollDirection(String bossesRiseAnimation) {
        this.bossesRiseAnimation = bossesRiseAnimation;
    }

    /** Classifies a world-space roll velocity against the player's yaw (degrees). */
    public static RollDirection of(Vec3 velocity, float yaw) {
        float rad = yaw * Mth.DEG_TO_RAD;
        // Same basis as Entity#getInputVector: forward = (-sin, cos), left = (cos, sin).
        double forward = -velocity.x * Mth.sin(rad) + velocity.z * Mth.cos(rad);
        double left = velocity.x * Mth.cos(rad) + velocity.z * Mth.sin(rad);
        if (Math.abs(forward) >= Math.abs(left)) {
            return forward >= 0 ? FORWARD : BACKWARD;
        }
        return left >= 0 ? LEFT : RIGHT;
    }
}
