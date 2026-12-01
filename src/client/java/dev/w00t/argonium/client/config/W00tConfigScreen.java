package dev.w00t.argonium.client.config;

import dev.w00t.argonium.W00tCompat;
import dev.w00t.argonium.W00tStats;
import dev.w00t.argonium.client.mesh.W00tMeshBridge;
import dev.w00t.argonium.config.CompanionConfigTuner;
import dev.w00t.argonium.config.W00tConfig;
import dev.w00t.argonium.config.W00tProfile;
import dev.w00t.argonium.mesh.ArgoniumMeshGate;
import dev.w00t.argonium.mesh.gui.ArgoniumMeshPopupScreen;
import net.minecraft.client.PreferredGraphicsApi;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public final class W00tConfigScreen extends Screen {
    private static final Identifier LOGO_ICON = Identifier.fromNamespaceAndPath("argonium", "icon.png");
    private static final int CARD_HALF_WIDTH = 172;

    private final Screen parent;
    private int statusTop;
    private int statusBottom;
    private int statsTop;
    private int statsBottom;
    private final String tuneStatus = formatTuneStatus(CompanionConfigTuner.getLastReport());

    public W00tConfigScreen(Screen parent) {
        super(Component.literal("Argonium"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        clearWidgets();
        int cx = this.width / 2;

        this.statusTop = 48;
        this.statusBottom = this.statusTop + 82;
        this.statsTop = this.statusBottom + 10;
        this.statsBottom = this.statsTop + 44;

        addRenderableWidget(Button.builder(Component.literal("Reset Stats"), btn -> W00tStats.reset())
                .bounds(cx + CARD_HALF_WIDTH - 80, this.statsTop + 12, 74, 20)
                .build());

        int actionY = this.statsBottom + 10;
        if (needsVulkanSwitch()) {
            addRenderableWidget(Button.builder(
                            Component.literal("Enable Vulkan (Recommended)"),
                            btn -> enableVulkan())
                    .bounds(cx - 105, actionY, 210, 20)
                    .build());
            actionY += 26;
        }

        int doneY = Math.max(actionY, this.height - 28);
        addRenderableWidget(Button.builder(Component.literal("Done"), btn -> onClose())
                .bounds(cx - 80, doneY, 160, 20)
                .build());
    }

    private boolean needsVulkanSwitch() {
        return this.minecraft != null
                && this.minecraft.options != null
                && ArgoniumMeshGate.backend() == ArgoniumMeshGate.State.OPENGL
                && this.minecraft.options.preferredGraphicsBackend().get() != PreferredGraphicsApi.VULKAN;
    }

    private void enableVulkan() {
        if (this.minecraft == null || this.minecraft.options == null) {
            return;
        }
        this.minecraft.options.preferredGraphicsBackend().set(PreferredGraphicsApi.VULKAN);
        this.minecraft.options.save();
        this.minecraft.gui.setScreen(new ArgoniumMeshPopupScreen(
                ArgoniumMeshPopupScreen.Variant.RESTART_REQUIRED, this));
    }

    private static String formatTuneStatus(CompanionConfigTuner.TuneReport report) {
        if (report == null) {
            return "Companion configs: Optimal";
        }
        return report.filesChanged() > 0
                ? report.formatShort() + " (restart if needed)"
                : report.formatShort();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        int cx = this.width / 2;

        String subtitle = "Plug & Play — All Optimizations Auto-Tuned";
        int headerWidth = Math.max(this.font.width(this.title), this.font.width(subtitle));
        int logoX = cx - (headerWidth + 32) / 2;
        int textX = logoX + 32;
        graphics.blit(RenderPipelines.GUI_TEXTURED, LOGO_ICON, logoX, 12, 0.0f, 0.0f, 24, 24, 24, 24);
        graphics.text(this.font, this.title, textX, 13, 0xFFFFFFFF);
        graphics.text(this.font, Component.literal(subtitle), textX, 26, 0xFFFFA088);

        int cardLeft = cx - CARD_HALF_WIDTH;
        int cardRight = cx + CARD_HALF_WIDTH;

        graphics.fill(cardLeft, this.statusTop, cardRight, this.statusBottom, 0x66000000);
        W00tProfile profile = W00tConfig.get().profile();
        int threads = Runtime.getRuntime().availableProcessors();
        graphics.text(this.font,
                Component.literal("Auto-Tuned: " + profile.displayName() + " | " + threads + " Threads"),
                cardLeft + 8, this.statusTop + 8, 0xFFFFFFFF);
        graphics.text(this.font,
                Component.literal("Terrain: " + W00tMeshBridge.formatStatus()),
                cardLeft + 8, this.statusTop + 23, 0xFF88CCFF);
        graphics.text(this.font,
                Component.literal(W00tCompat.formatCompatBadge()),
                cardLeft + 8, this.statusTop + 38, 0xFFBBBBBB);
        graphics.text(this.font,
                Component.literal(this.tuneStatus),
                cardLeft + 8, this.statusTop + 53, 0xFFEED277);
        graphics.text(this.font,
                Component.literal("Active: Mesh Shaders, GPU Occlusion, Caches, Dynamic FPS, Audio & Server"),
                cardLeft + 8, this.statusTop + 68, 0xFF99CCFF);

        graphics.fill(cardLeft, this.statsTop, cardRight, this.statsBottom, 0x66000000);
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
        graphics.text(this.font, Component.literal(clientLine), cardLeft + 8, this.statsTop + 8, 0xFF88FF88);
        graphics.text(this.font, Component.literal(serverLine), cardLeft + 8, this.statsTop + 23, 0xFFAAFFAA);
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.gui.setScreen(this.parent);
        }
    }
}
