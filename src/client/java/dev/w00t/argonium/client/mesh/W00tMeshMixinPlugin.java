package dev.w00t.argonium.client.mesh;

import dev.w00t.argonium.W00tCompat;
import dev.w00t.argonium.config.W00tConfig;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

/**
 * Gates the embedded Argonium Mesh mesh-shader client mixins on Argonium's
 * {@code meshShaderTerrain} config option and ensures we stand down if
 * an external mesh-shader mod is loaded.
 */
public final class W00tMeshMixinPlugin implements IMixinConfigPlugin {
    private boolean enabled;

    @Override
    public void onLoad(String mixinPackage) {
        this.enabled = W00tConfig.get().isMeshShaderTerrainEnabled() && !W00tCompat.hasExternalMeshMod();
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return this.enabled;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
}
