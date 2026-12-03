package dev.w00t.argonium.client.util;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;

public final class DimensionTransitionRenderer {
    private static final double GOLDEN_ANGLE = 2.399963229728653;

    private DimensionTransitionRenderer() {}

    public static void renderLoadingScreenGlow(GuiGraphicsExtractor graphics, long nowNs) {
        int w = graphics.guiWidth();
        int h = graphics.guiHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        double sec = nowNs * 1.0e-9;
        float pulse = 0.14f + 0.06f * (float) Math.sin(sec * 3.0);
        DimensionTransitionEffect.Theme theme = DimensionTransitionEffect.currentTheme();
        int bandH = Math.max(18, h / 5);
        int edgeColor = DimensionTransitionEffect.argb(pulse, theme.primaryRgb);
        int zeroColor = DimensionTransitionEffect.argb(0.0f, theme.primaryRgb);
        graphics.fillGradient(0, 0, w, bandH, edgeColor, zeroColor);
        graphics.fillGradient(0, h - bandH, w, h, zeroColor, edgeColor);
    }

    public static void spawnArrivalParticles(Minecraft mc, int wave) {
        if (mc == null) {
            return;
        }
        ClientLevel level = mc.level;
        LocalPlayer player = mc.player;
        if (level == null || player == null) {
            return;
        }
        DimensionTransitionEffect.Theme theme = DimensionTransitionEffect.currentTheme();
        int count = switch (theme) {
            case NETHER, END -> 12;
            case CUSTOM, OVERWORLD -> 10;
        };

        double px = player.getX();
        double py = player.getY() + player.getEyeHeight() * 0.65;
        double pz = player.getZ();
        double radiusBase = wave == 1 ? 0.85 : 1.55;
        double speedBase = wave == 1 ? 0.22 : 0.14;
        double angleOffset = wave == 1 ? 0.0 : 1.1;

        for (int i = 0; i < count; i++) {
            double theta = i * GOLDEN_ANGLE + angleOffset;
            double cos = Math.cos(theta);
            double sin = Math.sin(theta);
            double r = radiusBase + (i % 4) * 0.28;
            double yOff = ((i % 5) - 2) * 0.32;
            double x = px + cos * r;
            double y = py + yOff;
            double z = pz + sin * r;
            double vx = cos * speedBase;
            double vy = (theme == DimensionTransitionEffect.Theme.NETHER ? 0.14 : 0.06) + (i % 3) * 0.03;
            double vz = sin * speedBase;

            ParticleOptions particle = selectThemeParticle(theme, i);
            level.addParticle(particle, x, y, z, vx, vy, vz);
        }
    }

    private static ParticleOptions selectThemeParticle(DimensionTransitionEffect.Theme theme, int index) {
        return switch (theme) {
            case NETHER -> switch (index % 4) {
                case 0 -> ParticleTypes.PORTAL;
                case 1 -> ParticleTypes.FLAME;
                case 2 -> ParticleTypes.CRIMSON_SPORE;
                default -> ParticleTypes.SMALL_FLAME;
            };
            case END -> switch (index % 4) {
                case 0 -> ParticleTypes.REVERSE_PORTAL;
                case 1 -> ParticleTypes.END_ROD;
                case 2 -> ParticleTypes.PORTAL;
                default -> ParticleTypes.WARPED_SPORE;
            };
            case OVERWORLD -> switch (index % 4) {
                case 0 -> ParticleTypes.CLOUD;
                case 1 -> ParticleTypes.GLOW;
                case 2 -> ParticleTypes.ENCHANT;
                default -> ParticleTypes.END_ROD;
            };
            case CUSTOM -> switch (index % 4) {
                case 0 -> ParticleTypes.REVERSE_PORTAL;
                case 1 -> ParticleTypes.SOUL_FIRE_FLAME;
                case 2 -> ParticleTypes.ENCHANT;
                default -> ParticleTypes.GLOW;
            };
        };
    }
}
