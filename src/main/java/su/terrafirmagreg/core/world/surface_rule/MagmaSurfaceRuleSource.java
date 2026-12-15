package su.terrafirmagreg.core.world.surface_rule;

import java.util.HashMap;
import java.util.Map;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import com.gregtechceu.gtceu.common.data.GTBlocks;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.notenoughmail.kubejs_tfc.util.implementation.worldgen.ChunkGenAwareWorldGenerationContext;
import com.notenoughmail.kubejs_tfc.util.implementation.worldgen.KubeChunkDataGenerator;
import com.simibubi.create.content.decoration.palettes.AllPaletteStoneTypes;

import net.dries007.tfc.common.blocks.TFCBlocks;
import net.dries007.tfc.common.blocks.rock.Rock;
import net.dries007.tfc.world.ChunkGeneratorExtension;
import net.dries007.tfc.world.chunkdata.ChunkData;
import net.dries007.tfc.world.chunkdata.RockData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.SurfaceRules;
import net.minecraftforge.registries.ForgeRegistries;

import earth.terrarium.adastra.common.registry.ModBlocks;
import lombok.Getter;

import su.terrafirmagreg.core.common.data.blocks.TFGBlocks_Venus;
import su.terrafirmagreg.core.mixins.common.minecraft.SurfaceRulesContextAccessor;

public final class MagmaSurfaceRuleSource implements SurfaceRules.RuleSource {
    @Getter
    private final BlockState fallback;

    private final Map<Block, Block> magmaMap;

    private MagmaSurfaceRuleSource(BlockState fallback) {
        this.fallback = fallback;
        this.magmaMap = new HashMap<>(14);

        magmaMap.put(Blocks.BLACKSTONE, Blocks.MAGMA_BLOCK);
        magmaMap.put(TFCBlocks.ROCK_BLOCKS.get(Rock.GRANITE).get(Rock.BlockType.RAW).get(), TFCBlocks.MAGMA_BLOCKS.get(Rock.GRANITE).get());
        magmaMap.put(TFCBlocks.ROCK_BLOCKS.get(Rock.DIORITE).get(Rock.BlockType.RAW).get(), TFCBlocks.MAGMA_BLOCKS.get(Rock.DIORITE).get());
        magmaMap.put(TFCBlocks.ROCK_BLOCKS.get(Rock.GABBRO).get(Rock.BlockType.RAW).get(), TFCBlocks.MAGMA_BLOCKS.get(Rock.GABBRO).get());
        magmaMap.put(TFCBlocks.ROCK_BLOCKS.get(Rock.RHYOLITE).get(Rock.BlockType.RAW).get(), TFCBlocks.MAGMA_BLOCKS.get(Rock.RHYOLITE).get());
        magmaMap.put(TFCBlocks.ROCK_BLOCKS.get(Rock.BASALT).get(Rock.BlockType.RAW).get(), TFCBlocks.MAGMA_BLOCKS.get(Rock.BASALT).get());
        magmaMap.put(TFCBlocks.ROCK_BLOCKS.get(Rock.ANDESITE).get(Rock.BlockType.RAW).get(), TFCBlocks.MAGMA_BLOCKS.get(Rock.ANDESITE).get());
        magmaMap.put(TFCBlocks.ROCK_BLOCKS.get(Rock.DACITE).get(Rock.BlockType.RAW).get(), TFCBlocks.MAGMA_BLOCKS.get(Rock.DACITE).get());
        magmaMap.put(Blocks.DEEPSLATE, TFGBlocks_Venus.DEEPSLATE_MAGMA.get());
        magmaMap.put(ModBlocks.VENUS_STONE.get(), TFGBlocks_Venus.VENUS_STONE_MAGMA.get());
        magmaMap.put(ModBlocks.MOON_DEEPSLATE.get(), TFGBlocks_Venus.MOON_DEEPSLATE_MAGMA.get());
        magmaMap.put(GTBlocks.RED_GRANITE.get(), TFGBlocks_Venus.RED_GRANITE_MAGMA.get());
        magmaMap.put(AllPaletteStoneTypes.SCORCHIA.getBaseBlock().get(), TFGBlocks_Venus.SCORCHIA_MAGMA.get());
        magmaMap.put(ForgeRegistries.BLOCKS.getValue(ResourceLocation.fromNamespaceAndPath("betterend", "flavolite")), TFGBlocks_Venus.FLAVOLITE_MAGMA.get());
        magmaMap.put(ForgeRegistries.BLOCKS.getValue(ResourceLocation.fromNamespaceAndPath("betterend", "sandy_jadestone")), TFGBlocks_Venus.SANDY_JADESTONE_MAGMA.get());
    }

    public static final KeyDispatchDataCodec<MagmaSurfaceRuleSource> CODEC = KeyDispatchDataCodec.of(RecordCodecBuilder.create(inst -> inst.group(
            BlockState.CODEC.fieldOf("fallback").forGetter(MagmaSurfaceRuleSource::getFallback)).apply(inst, MagmaSurfaceRuleSource::new)));

    @Override
    public @NotNull KeyDispatchDataCodec<MagmaSurfaceRuleSource> codec() {
        return CODEC;
    }

    @Override
    public SurfaceRules.SurfaceRule apply(SurfaceRules.Context context) {
        // Most of this is copied from KJS-TFC's RockSurfaceRuleSource::apply
        final SurfaceRulesContextAccessor access = (SurfaceRulesContextAccessor) (Object) context;
        assert access != null;
        if (access.tfg$GetWorldCtx() instanceof ChunkGenAwareWorldGenerationContext aware && aware.chunkGenerator instanceof ChunkGeneratorExtension ext) {
            if (ext.chunkDataProvider().generator() instanceof KubeChunkDataGenerator gen) {
                final ChunkData data = ext.chunkDataProvider().get(access.tfg$GetChunk());
                gen.generateFullIfNot(data, access.tfg$GetChunk()); // Guarantee the RockRule has the surface y available. WORLD_SURFACE_WG and OCEAN_FLOOR_WG are available here
            }
            final RockData rocks = ext.chunkDataProvider().get(access.tfg$GetChunk()).getRockData();
            if (rocks.getCache() == null) {
                rocks.useCache(access.tfg$GetChunk().getPos());
            }
            return new MagmaSurfaceRuleSource.FluorapatiteRule(rocks, magmaMap, fallback);
        }

        return (x, y, z) -> fallback;
    }

    private record FluorapatiteRule(RockData rockData, Map<Block, Block> magmaMap, BlockState fallback) implements SurfaceRules.SurfaceRule {
        @Override
        public @Nullable BlockState tryApply(int x, int y, int z) {

            var magma = magmaMap.get(rockData.getRock(x, y, z).raw());

            if (magma == null) {
                return fallback;
            } else {
                return magma.defaultBlockState();
            }
        }
    }
}
