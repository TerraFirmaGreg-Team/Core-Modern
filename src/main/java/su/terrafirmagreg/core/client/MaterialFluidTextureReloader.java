package su.terrafirmagreg.core.client;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

import org.jetbrains.annotations.NotNull;

import com.gregtechceu.gtceu.api.data.chemical.material.Material;
import com.gregtechceu.gtceu.api.data.chemical.material.info.MaterialIconType;
import com.gregtechceu.gtceu.api.data.chemical.material.properties.FluidProperty;
import com.gregtechceu.gtceu.api.data.chemical.material.properties.PropertyKey;
import com.gregtechceu.gtceu.api.fluids.store.FluidStorageKey;
import com.gregtechceu.gtceu.api.fluids.store.FluidStorageKeys;
import com.gregtechceu.gtceu.api.registry.GTRegistries;
import com.gregtechceu.gtceu.api.registry.registrate.forge.GTClientFluidTypeExtensions;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Unit;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;

/**
 * Makes the material icon sets work for fluids - liquid / gas / molten / plasma
 * This listener resolves the textures on every resource reload
 */

public class MaterialFluidTextureReloader implements PreparableReloadListener {

    private static final String ICON_SET_TEXTURE_PREFIX = "block/material_sets/";

    @Override
    public @NotNull CompletableFuture<Void> reload(@NotNull PreparationBarrier barrier,
            @NotNull ResourceManager resourceManager, @NotNull ProfilerFiller preparationsProfiler,
            @NotNull ProfilerFiller reloadProfiler, @NotNull Executor backgroundExecutor,
            @NotNull Executor gameExecutor) {
        updateFluidTextures();
        return barrier.wait(Unit.INSTANCE).thenRun(() -> {
        });
    }

    public static void updateFluidTextures() {
        for (Material material : GTRegistries.MATERIALS) {
            FluidProperty property = material.getProperty(PropertyKey.FLUID);
            if (property == null)
                continue;

            for (FluidStorageKey key : FluidStorageKey.allKeys()) {
                var entry = property.getEntry(key);
                if (entry == null)
                    continue;

                Fluid fluid = entry.getFluid().get();
                if (!(IClientFluidTypeExtensions.of(fluid) instanceof GTClientFluidTypeExtensions extensions))
                    continue;

                ResourceLocation oldStill = extensions.getStillTexture();
                if (oldStill == null || !oldStill.getPath().startsWith(ICON_SET_TEXTURE_PREFIX))
                    continue;

                MaterialIconType iconType = key == FluidStorageKeys.LIQUID && material.requiresMetalFreezing()
                        ? MaterialIconType.molten
                        : key.getIconType();
                ResourceLocation still = iconType.getBlockTexturePath(material.getMaterialIconSet(), false);
                ResourceLocation flowing = oldStill.equals(extensions.getFlowingTexture()) ? still
                        : extensions.getFlowingTexture();

                extensions.setStillTexture(still);
                extensions.setFlowingTexture(flowing);

                var builder = entry.getBuilder();
                if (builder != null) {
                    builder.still(still);
                    builder.flowing(flowing);
                }
            }
        }
    }
}
