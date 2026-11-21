package net.dodgeunification.mixin;

import net.neoforged.fml.loading.FMLLoader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Skips mixins for optional mods that are not installed. Put such mixins under
 * {@code net.dodgeunification.mixin.compat.<modid>} and add the package here.
 * ModList is not ready this early, so presence comes from the loading mod list.
 */
public final class DodgeUnificationMixinPlugin implements IMixinConfigPlugin {
    private static final String PREFIX = "net.dodgeunification.mixin.";
    private static final Map<String, String> OPTIONAL_PACKAGES = Map.of(
            PREFIX + "compat.effectification.", "effectification",
            PREFIX + "compat.attributification.", "attributification"
    );

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        for (var entry : OPTIONAL_PACKAGES.entrySet()) {
            if (mixinClassName.startsWith(entry.getKey())) {
                return isLoaded(entry.getValue());
            }
        }
        return true;
    }

    private static boolean isLoaded(String modId) {
        return FMLLoader.getLoadingModList().getModFileById(modId) != null;
    }

    @Override
    public void onLoad(String mixinPackage) {}

    @Override
    public String getRefMapperConfig() {
        return null;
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
