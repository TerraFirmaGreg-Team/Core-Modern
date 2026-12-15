package su.terrafirmagreg.core.world.feature;

import org.jetbrains.annotations.Nullable;

import com.mojang.serialization.Codec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

// This is a copy of vanilla's BasaltColumnFeature

public class ColumnFeature extends Feature<ColumnFeatureConfig> {

    public ColumnFeature(Codec<ColumnFeatureConfig> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<ColumnFeatureConfig> context) {
        int seaLevel = context.chunkGenerator().getSeaLevel();
        BlockPos blockPos = context.origin();
        WorldGenLevel worldGenLevel = context.level();
        RandomSource randomSource = context.random();
        ColumnFeatureConfig config = context.config();

        if (!canPlaceAt(worldGenLevel, seaLevel, blockPos.mutable())) {
            return false;
        } else {
            int height = config.height().sample(randomSource);
            boolean bl = randomSource.nextFloat() < 0.9F;
            int variance = Math.min(height, bl ? 5 : 8);
            int amount = bl ? 50 : 15;
            boolean bl2 = false;

            for (BlockPos blockPos2 : BlockPos.randomBetweenClosed(
                    randomSource, amount, blockPos.getX() - variance, blockPos.getY(), blockPos.getZ() - variance, blockPos.getX() + variance, blockPos.getY(), blockPos.getZ() + variance)) {
                int m = height - blockPos2.distManhattan(blockPos);
                if (m >= 0) {
                    bl2 |= this.placeColumn(worldGenLevel, seaLevel, blockPos2, m, config.reach().sample(randomSource), randomSource, config.source(), config.blocks());
                }
            }

            return bl2;
        }
    }

    private boolean placeColumn(WorldGenLevel level, int seaLevel, BlockPos pos, int distance, int reach, RandomSource random, BlockStateProvider bsp, BlockPredicate predicate) {
        boolean bl = false;

        for (BlockPos blockPos : BlockPos.betweenClosed(pos.getX() - reach, pos.getY(), pos.getZ() - reach, pos.getX() + reach, pos.getY(), pos.getZ() + reach)) {
            int i = blockPos.distManhattan(pos);
            BlockPos blockPos2 = isAirOrLavaOcean(level, seaLevel, blockPos)
                    ? findSurface(level, seaLevel, blockPos.mutable(), i)
                    : findAir(level, blockPos.mutable(), i);
            if (blockPos2 != null) {
                int j = distance - i / 2;

                for (BlockPos.MutableBlockPos mutableBlockPos = blockPos2.mutable(); j >= 0; --j) {
                    if (isAirOrLavaOcean(level, seaLevel, mutableBlockPos)) {
                        this.setBlock(level, mutableBlockPos, bsp.getState(random, mutableBlockPos));
                        mutableBlockPos.move(Direction.UP);
                        bl = true;
                    } else {
                        if (predicate.test(level, mutableBlockPos)) {
                            break;
                        }

                        mutableBlockPos.move(Direction.UP);
                    }
                }
            }
        }

        return bl;
    }

    @Nullable
    private static BlockPos findSurface(LevelAccessor level, int seaLevel, BlockPos.MutableBlockPos pos, int distance) {
        while (pos.getY() > level.getMinBuildHeight() + 1 && distance > 0) {
            --distance;
            if (canPlaceAt(level, seaLevel, pos)) {
                return pos;
            }

            pos.move(Direction.DOWN);
        }

        return null;
    }

    private static boolean canPlaceAt(LevelAccessor level, int seaLevel, BlockPos.MutableBlockPos pos) {
        if (!isAirOrLavaOcean(level, seaLevel, pos)) {
            return false;
        } else {
            BlockState blockState = level.getBlockState(pos.move(Direction.DOWN));
            pos.move(Direction.UP);
            return !blockState.isAir() && canPlaceOn(blockState.getBlock());
        }
    }

    @Nullable
    private static BlockPos findAir(LevelAccessor level, BlockPos.MutableBlockPos pos, int distance) {
        while (pos.getY() < level.getMaxBuildHeight() && distance > 0) {
            --distance;
            BlockState blockState = level.getBlockState(pos);
            if (!canPlaceOn(blockState.getBlock())) {
                return null;
            }

            if (blockState.isAir()) {
                return pos;
            }

            pos.move(Direction.UP);
        }

        return null;
    }

    private static boolean isAirOrLavaOcean(LevelAccessor level, int seaLevel, BlockPos pos) {
        BlockState blockState = level.getBlockState(pos);
        return blockState.isAir() || blockState.is(Blocks.LAVA) && pos.getY() <= seaLevel;
    }

    private static boolean canPlaceOn(Block block) {
        return block != Blocks.LAVA && block != Blocks.BEDROCK && !block.defaultBlockState().is(BlockTags.INFINIBURN_NETHER);
    }
}
