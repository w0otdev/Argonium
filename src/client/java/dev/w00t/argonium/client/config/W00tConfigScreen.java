package dev.w00t.argonium.client.config;

import dev.w00t.argonium.W00tCompat;
import dev.w00t.argonium.W00tStats;
import dev.w00t.argonium.client.util.HudCacheState;
import dev.w00t.argonium.config.CompanionConfigTuner;
import dev.w00t.argonium.config.W00tConfig;
import dev.w00t.argonium.config.W00tProfile;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class W00tConfigScreen extends Screen {
    private final Screen parent;
    private int panelTop;
    private int panelBottom;
    private int profileDescY;
    private int statusY;
    private String tuneStatus = formatTuneStatus(CompanionConfigTuner.getLastReport());

    public W00tConfigScreen(Screen parent) {
        super(Component.literal("Argonium — Auto-Tuned Performance"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        clearWidgets();
        W00tConfig cfg = W00tConfig.get();
        int cx = this.width / 2;

        int profileY = 42;
        W00tProfile p = cfg.profile();
        addRenderableWidget(Button.builder(
                        Component.literal("Preset: " + p.displayName()),
                        btn -> {
                            W00tProfile next = cfg.cyclePreset();
                            HudCacheState.invalidate();
                            this.tuneStatus = formatTuneStatus(CompanionConfigTuner.getLastReport());
                            btn.setMessage(Component.literal("Preset: " + next.displayName()));
                            btn.setTooltip(Tooltip.create(Component.literal(next.description())));
                        })
                .bounds(cx - 150, profileY, 300, 20)
                .tooltip(Tooltip.create(Component.literal(p.description())))
                .build());

        this.profileDescY = profileY + 25;

        int startY = profileY + 38;
        for (int i = 0; i < W00tConfig.CATEGORIES.size(); i++) {
            W00tConfig.CategoryOption opt = W00tConfig.CATEGORIES.get(i);
            int y = startY + i * 22;
            addRenderableWidget(Button.builder(
                            formatCategoryLabel(opt, cfg),
                            btn -> {
                                boolean next = !opt.getter().apply(cfg);
                                opt.setter().accept(cfg, next);
                                cfg.save();
                                if ("autotune".equals(opt.key()) && next) {
                                    this.tuneStatus = formatTuneStatus(CompanionConfigTuner.runAutoTune(cfg));
                                }
                                HudCacheState.invalidate();
                                btn.setMessage(formatCategoryLabel(opt, cfg));
                            })
                    .bounds(cx - 130, y, 260, 20)
                    .tooltip(Tooltip.create(Component.literal(opt.tooltip())))
                    .build());
        }

        this.panelTop = startY + W00tConfig.CATEGORIES.size() * 22 + 6;
        this.panelBottom = this.panelTop + 44;
        this.statusY = this.panelBottom + 5;

        addRenderableWidget(Button.builder(Component.literal("Reset Stats"), btn -> W00tStats.reset())
                .bounds(cx + 88, this.panelTop + 12, 76, 20)
                .build());

        int bottomY = Math.max(this.panelBottom + 18, this.height - 28);
        addRenderableWidget(Button.builder(Component.literal("Reset Defaults"), btn -> {
            cfg.resetDefaults();
            HudCacheState.invalidate();
            this.tuneStatus = formatTuneStatus(CompanionConfigTuner.getLastReport());
            init();
        }).bounds(cx - 150, bottomY, 145, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Done"), btn -> onClose())
                .bounds(cx + 5, bottomY, 145, 20).build());
    }

    private static String formatTuneStatus(CompanionConfigTuner.TuneReport report) {
        if (report == null) {
            return "";
        }
        return report.filesChanged() > 0
                ? report.formatShort() + " (restart to apply)"
                : report.formatShort();
    }

    private static Component formatCategoryLabel(W00tConfig.CategoryOption opt, W00tConfig cfg) {
        boolean on = opt.getter().apply(cfg);
        return Component.literal(opt.label() + ": " + (on ? "ON" : "OFF"));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        int cx = this.width / 2;

        graphics.centeredText(this.font, this.title, cx, 12, 0xFFFFFFFF);
        graphics.centeredText(this.font, Component.literal(W00tCompat.formatCompatBadge()), cx, 24, 0xFF88CCFF);

        W00tProfile p = W00tConfig.get().profile();
        graphics.centeredText(this.font, Component.literal(p.description()), cx, this.profileDescY, 0xFFBBBBBB);

        int panelLeft = cx - 172;
        int panelRight = cx + 172;
        graphics.fill(panelLeft, this.panelTop, panelRight, this.panelBottom, 0x66000000);

        String clientLine = String.format(
                "Client | HUD:%d  Ent:%d  BE:%d  Quads:%d  Font:%d  Audio:%d",
                W00tStats.hudFramesReused.sum(),
                W00tStats.entitiesDensityCulled.sum(),
                W00tStats.blockEntitiesCulled.sum(),
                W00tStats.modelQuadsCulled.sum(),
                W00tStats.fontWidthCacheHits.sum(),
                W00tStats.soundsEarlyCulled.sum()
        );
        String serverLine = String.format(
                "Server | Recipe:%d  Drop:%d  Coll:%d  Vill:%d  Fluid:%d  Pick:%d",
                W00tStats.recipeCacheHits.sum() + W00tStats.furnaceNegativeHits.sum(),
                W00tStats.dropsPreMerged.sum(),
                W00tStats.collisionsCapped.sum(),
                W00tStats.villagerTicksSaved.sum(),
                W00tStats.fluidTicksDeferred.sum(),
                W00tStats.pickupScansThrottled.sum()
        );
        graphics.text(this.font, Component.literal(clientLine), panelLeft + 8, this.panelTop + 8, 0xFF88FF88);
        graphics.text(this.font, Component.literal(serverLine), panelLeft + 8, this.panelTop + 23, 0xFFAAFFAA);
        if (this.tuneStatus != null && !this.tuneStatus.isEmpty()) {
            graphics.centeredText(this.font, Component.literal(this.tuneStatus), cx, this.statusY, 0xFFEED277);
        }
    }

    @Override
    public void onClose() {
        W00tConfig.get().save();
        if (this.minecraft != null) {
            this.minecraft.gui.setScreen(this.parent);
        }
    }
}
