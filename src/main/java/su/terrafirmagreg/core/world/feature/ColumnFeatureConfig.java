package su.terrafirmagreg.core.world.feature;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

public record ColumnFeatureConfig(IntProvider reach, IntProvider height, BlockStateProvider source, BlockPredicate blocks) implements FeatureConfiguration {

    public static final Codec<ColumnFeatureConfig> CODEC = RecordCodecBuilder.create((instance) -> instance.group(
            IntProvider.codec(0, 5).fieldOf("reach").forGetter(ColumnFeatureConfig::reach),
            IntProvider.codec(1, 20).fieldOf("height").forGetter(ColumnFeatureConfig::height),
            BlockStateProvider.CODEC.fieldOf("source").forGetter(ColumnFeatureConfig::source),
            BlockPredicate.CODEC.fieldOf("blocks").forGetter(ColumnFeatureConfig::blocks))
            .apply(instance, ColumnFeatureConfig::new));

}
