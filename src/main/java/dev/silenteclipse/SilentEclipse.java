package dev.silenteclipse;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;

import dev.silenteclipse.client.config.EclipseConfig;

/** Client-only mod entry point. */
@Mod(value = SilentEclipse.MODID, dist = Dist.CLIENT)
public class SilentEclipse {
    public static final String MODID = "silent_eclipse";

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }

    public SilentEclipse(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, EclipseConfig.SPEC);
    }
}
