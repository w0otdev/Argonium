package dev.w00t.argonium.client.mesh;

import dev.w00t.argonium.client.config.W00tConfigScreen;
import dev.w00t.argonium.mesh.ArgoniumMeshConfig;
import dev.w00t.argonium.mesh.ArgoniumMeshExtendedRd;
import dev.w00t.argonium.mesh.ArgoniumMeshGate;
import dev.w00t.argonium.mesh.ArgoniumMeshLaunchCheck;
import dev.w00t.argonium.mesh.ArgoniumMeshPlatform;
import dev.w00t.argonium.mesh.ArgoniumMeshSmokeRun;
import dev.w00t.argonium.W00tCompat;
import dev.w00t.argonium.W00tMod;
import dev.w00t.argonium.config.W00tConfig;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

import java.nio.file.Path;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Installs the Fabric platform services for the embedded Argonium Mesh
 * VK_EXT_mesh_shader + GPU Visibility + GPU Occlusion Culling engine
 * inside Argonium.
 */
public final class W00tMeshBridge {
    private static volatile boolean initialized;

    private W00tMeshBridge() {}

    public static void init() {
        if (!W00tConfig.get().isMeshShaderTerrainEnabled()) {
            W00tMod.LOGGER.info("[Argonium] Vulkan Mesh Shader terrain engine disabled by config.");
            return;
        }
        if (W00tCompat.hasExternalMeshMod()) {
            W00tMod.LOGGER.info("[Argonium] External mesh-shader mod detected; embedded mesh shader engine stood down.");
            return;
        }

        ArgoniumMeshPlatform.install(new Services());
        ArgoniumMeshConfig meshCfg = ArgoniumMeshConfig.get();
        if (W00tConfig.get().isAutoTuneModConfigsEnabled()
                && meshCfg.applyAutoTune(W00tCompat.hasFogModConflict())) {
            meshCfg.save();
        }
        ArgoniumMeshGate.init();
        ArgoniumMeshLaunchCheck.run();
        ArgoniumMeshExtendedRd.init();
        ArgoniumMeshSmokeRun.installIfRequested();

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, buildContext) ->
                dispatcher.register(ClientCommands.literal("argonium-mesh").executes(ctx -> {
                    openOptionsScreen();
                    return 1;
                })));

        initialized = true;
        W00tMod.LOGGER.info("[Argonium] Embedded Vulkan Mesh Shader engine initialized (Sodium 0.9.2/0.9.3 GPU Visibility & Occlusion Culling armed).");
    }

    public static void openOptionsScreen() {
        Minecraft mc = Minecraft.getInstance();
        if (mc != null) {
            mc.schedule(() -> mc.gui.setScreen(
                    dev.w00t.argonium.client.config.ArgoniumSettings.create(mc.gui.screen())));
        }
    }

    public static String formatStatus() {
        if (W00tCompat.hasExternalMeshMod()) {
            return "MeshShader=EXTERNAL";
        }
        if (!W00tConfig.get().isMeshShaderTerrainEnabled()) {
            return "MeshShader=OFF";
        }
        if (!initialized) {
            return "MeshShader=UNINITIALIZED";
        }
        ArgoniumMeshGate.State state = ArgoniumMeshGate.state();
        if (state == ArgoniumMeshGate.State.SODIUM_PRESENT) {
            return "MeshShader=" + (ArgoniumMeshGate.sodiumAdapterArmed()
                    ? "ACTIVE(Sodium+VK_EXT_mesh_shader)"
                    : "STANDBY(" + ArgoniumMeshGate.backend() + ")");
        }
        return "MeshShader=" + state;
    }

    /** {@link #formatStatus()} in words a player can read, for the status screen. */
    public static String friendlyStatus() {
        if (W00tCompat.hasExternalMeshMod()) {
            return "Handled by another mesh shader mod";
        }
        if (!W00tConfig.get().isMeshShaderTerrainEnabled()) {
            return "Off";
        }
        if (!initialized) {
            return "Starting up";
        }
        ArgoniumMeshGate.State state = ArgoniumMeshGate.state();
        if (state == ArgoniumMeshGate.State.SODIUM_PRESENT) {
            return ArgoniumMeshGate.sodiumAdapterArmed()
                    ? "Active (mesh shaders + Sodium)"
                    : "Standby (" + ArgoniumMeshGate.backend() + ")";
        }
        return switch (state.name()) {
            case "VULKAN_MESH_SHADERS" -> "Active (mesh shaders)";
            case "OPENGL" -> "Standby (needs Vulkan)";
            default -> state.name().toLowerCase(java.util.Locale.ROOT).replace('_', ' ');
        };
    }

    private static final class Services implements ArgoniumMeshPlatform.Services {
        @Override
        public Path gameDir() {
            return FabricLoader.getInstance().getGameDir();
        }

        @Override
        public Path configDir() {
            return FabricLoader.getInstance().getConfigDir();
        }

        @Override
        public void onEndClientTick(Consumer<Minecraft> callback) {
            ClientTickEvents.END_CLIENT_TICK.register(callback::accept);
        }

        @Override
        public boolean isDevelopment() {
            return FabricLoader.getInstance().isDevelopmentEnvironment();
        }

        @Override
        public boolean isModLoaded(String modId) {
            return FabricLoader.getInstance().isModLoaded(modId);
        }

        @Override
        public boolean sodiumAdapterAvailable() {
            return true;
        }

        @Override
        public Optional<String> modVersion(String modId) {
            return FabricLoader.getInstance().getModContainer(modId)
                    .map(c -> c.getMetadata().getVersion().getFriendlyString());
        }
    }
}
