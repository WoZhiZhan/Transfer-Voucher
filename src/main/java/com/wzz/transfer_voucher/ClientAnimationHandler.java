package com.wzz.transfer_voucher;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class ClientAnimationHandler {

    private static TeleportAnimation currentAnimation = null;

    public static void startTeleportAnimation() {
        currentAnimation = new TeleportAnimation(25);
    }

    public static float getCameraRoll(float partialTick) {
        if (currentAnimation == null) return 0f;
        return currentAnimation.getRoll(partialTick);
    }

    public static void tick() {
        if (currentAnimation != null && currentAnimation.tick()) {
            currentAnimation = null;
        }
    }

    @OnlyIn(Dist.CLIENT)
    private static class TeleportAnimation {
        private final int totalDuration;
        private int currentTick = 0;

        public TeleportAnimation(int duration) {
            this.totalDuration = Math.max(1, duration);
        }

        public float getRoll(float partialTick) {
            double progress = Math.min(1.0, (currentTick + partialTick) / totalDuration);
            if (progress < 0.4) {
                // 快速翻滚到180°
                double t = progress / 0.4;
                return (float) (180.0 * easeOutCubic(t));
            } else {
                // 缓慢归位
                double t = (progress - 0.4) / 0.6;
                return (float) (180.0 * (1.0 - easeInOutCubic(t)));
            }
        }

        public boolean tick() {
            currentTick++;
            return currentTick > totalDuration;
        }

        private double easeOutCubic(double t) {
            return 1 - Math.pow(1 - t, 3);
        }

        private double easeInOutCubic(double t) {
            return t < 0.5 ? 4 * t * t * t : 1 - Math.pow(-2 * t + 2, 3) / 2;
        }
    }
}