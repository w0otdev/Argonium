package dev.w00t.argonium.client.config;

import dev.w00t.argonium.W00tCompat;
import dev.w00t.argonium.W00tStats;
import dev.w00t.argonium.client.mesh.W00tMeshBridge;
import dev.w00t.argonium.config.CompanionConfigTuner;
import dev.w00t.argonium.config.W00tConfig;
import dev.w00t.argonium.mesh.ArgoniumMeshGate;
import dev.w00t.argonium.mesh.gui.ArgoniumMeshPopupScreen;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.PreferredGraphicsApi;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;
import java.util.function.LongSupplier;

/**
 * Argonium's status screen: what is running and what it has saved, laid out
 * as labelled rows instead of packed debug strings. Settings themselves live
 * on Sodium's Argonium page (or {@link W00tSettingsScreen} without Sodium).
 */
public final class W00tConfigScreen extends Screen {
    private static final Identifier LOGO_ICON = Identifier.fromNamespaceAndPath("argonium", "icon.png");

    private static final int MAX_PANEL_WIDTH = 380;
    private static final int LINE = 11;
    private static final int PAD = 8;

    private static final int COLOR_TITLE = 0xFFFFFFFF;
    private static final int COLOR_SUBTITLE = 0xFF9A9A9A;
    private static final int COLOR_HEADING = 0xFFEA6E52;
    private static final int COLOR_LABEL = 0xFFA8A8A8;
    private static final int COLOR_VALUE = 0xFFFFFFFF;
    private static final int COLOR_GOOD = 0xFF7FD67F;
    private static final int COLOR_PANEL = 0x88000000;

    private record Stat(String label, LongSupplier value) {}

    private static final List<Stat> CLIENT_STATS = List.of(
            new Stat("HUD frames reused", W00tStats.hudFramesReused::sum),
            new Stat("Entities culled", W00tStats.entitiesDensityCulled::sum),
            new Stat("Block entities culled", W00tStats.blockEntitiesCulled::sum),
            new Stat("Model faces culled", W00tStats.modelQuadsCulled::sum),
            new Stat("Sounds skipped", W00tStats.soundsEarlyCulled::sum)
    );

    private static final List<Stat> WORLD_STATS = List.of(
            new Stat("Recipe cache hits", () -> W00tStats.recipeCacheHits.sum() + W00tStats.furnaceNegativeHits.sum()),
            new Stat("Item drops merged", W00tStats.dropsPreMerged::sum),
            new Stat("Villager ticks saved", W00tStats.villagerTicksSaved::sum),
            new Stat("Fluid ticks smoothed", W00tStats.fluidTicksDeferred::sum),
            new Stat("Collisions capped", W00tStats.collisionsCapped::sum)
    );

    private final Screen parent;
    private final boolean showSettingsButton;
    private final String version;
    private final String tuneStatus;

    private int panelLeft;
    private int panelRight;
    private int statusTop;
    private int statsTop;
    private int panelBottom;
    private final List<Row> statusRows = new ArrayList<>();

    private record Row(String label, List<FormattedCharSequence> lines, int color) {}

    public W00tConfigScreen(Screen parent) {
        this(parent, true);
    }

    /** @param showSettingsButton false when opened FROM the settings page, so it does not link back to itself */
    public W00tConfigScreen(Screen parent, boolean showSettingsButton) {
        super(Component.translatable("argonium.status.title"));
        this.parent = parent;
        this.showSettingsButton = showSettingsButton;
        this.version = FabricLoader.getInstance().getModContainer("argonium")
                .map(c -> c.getMetadata().getVersion().getFriendlyString())
                .map(v -> v.indexOf('+') > 0 ? v.substring(0, v.indexOf('+')) : v)
                .orElse("");
        this.tuneStatus = formatTuneStatus(CompanionConfigTuner.getLastReport());
    }

    @Override
    protected void init() {
        clearWidgets();
        int cx = this.width / 2;
        int panelWidth = Math.min(MAX_PANEL_WIDTH, this.width - 20);
        this.panelLeft = cx - panelWidth / 2;
        this.panelRight = cx + panelWidth / 2;

        buildStatusRows(panelWidth);

        this.statusTop = 44;
        int statusHeight = PAD + LINE + 4 + rowsHeight() + PAD - 2;
        this.statsTop = this.statusTop + statusHeight + 6;
        int statRows = Math.max(CLIENT_STATS.size(), WORLD_STATS.size());
        this.panelBottom = this.statsTop + PAD + LINE + 4 + statRows * LINE + PAD - 2;

        // Footer: [Settings] [Reset Stats] [Done], plus Vulkan when it would help.
        int buttonY = Math.max(this.panelBottom + 8, this.height - 28);
        List<Button> footer = new ArrayList<>();
        if (needsVulkanSwitch()) {
            footer.add(Button.builder(Component.translatable("argonium.status.enable_vulkan"),
                    btn -> enableVulkan()).width(150).build());
        }
        if (this.showSettingsButton) {
            footer.add(Button.builder(Component.translatable("argonium.status.settings"),
                    btn -> openSettings()).width(100).build());
        }
        footer.add(Button.builder(Component.translatable("argonium.status.reset_stats"),
                btn -> W00tStats.reset()).width(100).build());
        footer.add(Button.builder(Component.translatable("gui.done"), btn -> onClose()).width(100).build());

        int gap = 6;
        int total = -gap;
        for (Button b : footer) {
            total += b.getWidth() + gap;
        }
        int x = cx - total / 2;
        for (Button b : footer) {
            b.setPosition(x, buttonY);
            addRenderableWidget(b);
            x += b.getWidth() + gap;
        }
    }

    private void buildStatusRows(int panelWidth) {
        this.statusRows.clear();
        int labelWidth = 0;
        String[] labels = {"Preset", "Terrain", "Mod configs", "Works with"};
        for (String l : labels) {
            labelWidth = Math.max(labelWidth, this.font.width(l));
        }
        int valueWidth = Math.max(60, panelWidth - 2 * PAD - labelWidth - 10);

        String compat = W00tCompat.formatCompatBadge();
        if (compat.startsWith("Compat: ")) {
            compat = compat.substring("Compat: ".length());
        }
        String terrain = W00tMeshBridge.friendlyStatus();

        addRow("Preset", W00tConfig.get().profile().displayName, COLOR_VALUE, valueWidth);
        addRow("Terrain", terrain, terrain.startsWith("Active") ? COLOR_GOOD : COLOR_VALUE, valueWidth);
        addRow("Mod configs", this.tuneStatus, COLOR_VALUE, valueWidth);
        addRow("Works with", compat, COLOR_VALUE, valueWidth);
    }

    private void addRow(String label, String value, int color, int valueWidth) {
        List<FormattedCharSequence> lines = this.font.split(FormattedText.of(value), valueWidth);
        if (lines.size() > 3) {
            lines = new ArrayList<>(lines.subList(0, 3));
        }
        this.statusRows.add(new Row(label, lines, color));
    }

    private int rowsHeight() {
        int h = 0;
        for (Row r : this.statusRows) {
            h += Math.max(1, r.lines().size()) * LINE + 2;
        }
        return h;
    }

    private void openSettings() {
        if (this.minecraft == null) {
            return;
        }
        this.minecraft.gui.setScreen(ArgoniumSettings.usesSodiumPage()
                ? ArgoniumSettings.create(this)
                : new W00tSettingsScreen(this));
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
            return "Already optimal";
        }
        return report.filesChanged() > 0
                ? report.formatShort() + " (restart to apply)"
                : report.formatShort();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        int cx = this.width / 2;

        // Header: logo, name, version.
        Component name = Component.literal("Argonium");
        String sub = this.version.isEmpty() ? "Status" : "v" + this.version + "  ·  Status";
        int headerWidth = 28 + Math.max(this.font.width(name), this.font.width(sub));
        int logoX = cx - headerWidth / 2;
        graphics.blit(RenderPipelines.GUI_TEXTURED, LOGO_ICON, logoX, 10, 0.0f, 0.0f, 24, 24, 24, 24);
        graphics.text(this.font, name, logoX + 28, 11, COLOR_TITLE);
        graphics.text(this.font, Component.literal(sub), logoX + 28, 23, COLOR_SUBTITLE);

        // Status card.
        int statusBottom = this.statsTop - 6;
        graphics.fill(this.panelLeft, this.statusTop, this.panelRight, statusBottom, COLOR_PANEL);
        int y = this.statusTop + PAD;
        graphics.text(this.font, Component.literal("Status"), this.panelLeft + PAD, y, COLOR_HEADING);
        y += LINE + 4;
        int labelWidth = 0;
        for (Row r : this.statusRows) {
            labelWidth = Math.max(labelWidth, this.font.width(r.label()));
        }
        int valueX = this.panelLeft + PAD + labelWidth + 10;
        for (Row r : this.statusRows) {
            graphics.text(this.font, Component.literal(r.label()), this.panelLeft + PAD, y, COLOR_LABEL);
            for (FormattedCharSequence line : r.lines()) {
                graphics.text(this.font, line, valueX, y, r.color());
                y += LINE;
            }
            if (r.lines().isEmpty()) {
                y += LINE;
            }
            y += 2;
        }

        // Statistics card: two labelled columns.
        graphics.fill(this.panelLeft, this.statsTop, this.panelRight, this.panelBottom, COLOR_PANEL);
        y = this.statsTop + PAD;
        int mid = (this.panelLeft + this.panelRight) / 2;
        graphics.text(this.font, Component.literal("Client"), this.panelLeft + PAD, y, COLOR_HEADING);
        graphics.text(this.font, Component.literal("World"), mid + PAD, y, COLOR_HEADING);
        y += LINE + 4;
        drawStats(graphics, CLIENT_STATS, this.panelLeft + PAD, mid - PAD, y);
        drawStats(graphics, WORLD_STATS, mid + PAD, this.panelRight - PAD, y);
        graphics.fill(mid, this.statsTop + PAD, mid + 1, this.panelBottom - PAD, 0x33FFFFFF);
    }

    private void drawStats(GuiGraphicsExtractor graphics, List<Stat> stats, int left, int right, int y) {
        for (Stat s : stats) {
            String value = compact(s.value().getAsLong());
            graphics.text(this.font, Component.literal(s.label()), left, y, COLOR_LABEL);
            graphics.text(this.font, Component.literal(value), right - this.font.width(value), y, COLOR_VALUE);
            y += LINE;
        }
    }

    static String compact(long n) {
        if (n < 1_000L) {
            return Long.toString(n);
        }
        if (n < 1_000_000L) {
            return String.format(java.util.Locale.ROOT, "%.1fk", n / 1_000.0);
        }
        if (n < 1_000_000_000L) {
            return String.format(java.util.Locale.ROOT, "%.1fM", n / 1_000_000.0);
        }
        return String.format(java.util.Locale.ROOT, "%.1fB", n / 1_000_000_000.0);
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.gui.setScreen(this.parent);
        }
    }
}
