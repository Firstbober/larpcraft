package com.firstbober.larpcraft.core.mixin;

import com.firstbober.larpcraft.core.FeatureToggle;
import net.fabricmc.loader.api.ModContainer;
import net.glasslauncher.mods.gcapi3.impl.GCCore;
import net.glasslauncher.mods.gcapi3.impl.GlassYamlFile;
import net.glasslauncher.mods.gcapi3.impl.object.ConfigCategoryHandler;
import net.glasslauncher.mods.gcapi3.impl.object.ConfigEntryHandler;
import net.glasslauncher.mods.gcapi3.impl.object.ConfigHandlerBase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Field;

/**
 * Makes GCAPI 3.2.5's server config sync reach the mods that read their config objects.
 *
 * <p>GCAPI keeps each entry's current value in its own handler and copies it into the config object's field
 * only when a config is saved. A reload therefore never updated the fields, and the server-join reload
 * additionally passed the {@code @ConfigRoot} annotation where {@code loadModConfig} expects the config
 * object. With both repaired, the server's values reach the fields on join and the local file's on leave.
 */
@Mixin(value = GCCore.class, remap = false)
abstract class GcapiConfigSyncMixin {
    /** Registry participation is fixed before startup; later config reloads must not change it. */
    @Inject(method = "onPreLaunch", at = @At("RETURN"))
    private void larpcraft$captureFeatureToggles(CallbackInfo ci) {
        for (var entry : GCCore.MOD_CONFIGS.values()) {
            if (entry.configObject() instanceof FeatureToggle toggle) {
                toggle.captureStartupToggle();
            }
        }
    }

    @ModifyArgs(method = "loadServerConfig", at = @At(value = "INVOKE",
        target = "loadModConfig(Ljava/lang/Object;Lnet/fabricmc/loader/api/ModContainer;Ljava/lang/reflect/Field;Ljava/lang/String;Lnet/glasslauncher/mods/gcapi3/impl/GlassYamlFile;)V"))
    private static void larpcraft$loadTheConfigObject(Args args) {
        args.set(0, GCCore.MOD_CONFIGS.get(args.<String>get(3)).configObject());
    }

    /** A reload replaces the handlers; nothing else copies their values into the config object. */
    @Inject(method = "loadModConfig", at = @At("TAIL"))
    private static void larpcraft$writeLoadedValues(Object rootConfigObject, ModContainer modContainer,
                                                  Field configField, String configID, GlassYamlFile jsonOverride,
                                                  CallbackInfo ci) {
        larpcraft$writeFields(GCCore.MOD_CONFIGS.get(configID).configCategoryHandler());
    }

    @Unique
    private static void larpcraft$writeFields(ConfigCategoryHandler category) {
        for (ConfigHandlerBase handler : category.values.values()) {
            if (handler instanceof ConfigCategoryHandler child) {
                larpcraft$writeFields(child);
            } else if (handler instanceof ConfigEntryHandler<?> entry) {
                try {
                    entry.saveToField();
                } catch (IllegalAccessException e) {
                    throw new IllegalStateException("Cannot write config entry " + entry.id, e);
                }
            }
        }
    }
}
