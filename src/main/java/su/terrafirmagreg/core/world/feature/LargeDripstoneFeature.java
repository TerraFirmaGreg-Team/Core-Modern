package su.terrafirmagreg.core.world.feature;

import java.util.Optional;

import com.mojang.serialization.Codec;

import net.dries007.tfc.util.EnvironmentHelpers;
import net.dries007.tfc.util.Helpers;
import net.dries007.tfc.world.chunkdata.ChunkDataProvider;
import net.dries007.tfc.world.chunkdata.RockData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderSet;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.FloatProvider;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Column;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.DripstoneUtils;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.phys.Vec3;

/**
 * Mostly copied from here (which itself is mostly copied from vanilla), but with TFC rock layers added:
 * https://github.com/Apollounknowndev/lithostitched/blob/1.20.1/common/src/main/java/dev/worldgen/lithostitched/worldgen/feature/LargeDripstoneFeature.java
 */

public class LargeDripstoneFeature extends Feature<LargeDripstoneConfig> {

    public LargeDripstoneFeature(Codec<LargeDripstoneConfig> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<LargeDripstoneConfig> context) {
        WorldGenLevel level = context.level();
        BlockPos origin = context.origin();
        LargeDripstoneConfig config = context.config();
        RandomSource random = context.random();

        if (!EnvironmentHelpers.isWorldgenReplaceable(level, origin)) {
            return false;
        } else {
            Optional<Column> column = Column.scan(level, origin, config.floorToCeilingSearchRange(), DripstoneUtils::isEmptyOrWaterOrLava,
                    state -> isReplaceableOrLava(state, config.replaceableBlocks()));
            if (column.isPresent() && column.get() instanceof Column.Range range) {
                if (range.height() < 4) {
                    return false;
                } else {
                    final ChunkDataProvider provider = ChunkDataProvider.get(context.chunkGenerator());
                    final RockData rockData = provider.get(context.level(), origin).getRockData();

                    int unclampedRadius = (int) (range.height() * config.maxColumnRadiusToCaveHeightRatio());
                    int maxRadius = Mth.clamp(unclampedRadius, config.columnRadius().getMinValue(), config.columnRadius().getMaxValue());

                    int radius = Mth.randomBetweenInclusive(random, config.columnRadius().getMinValue(), maxRadius);

                    LargeDripstoneFeature.LargeDripstone ceilingDripstone = makeDripstone(
                            rockData, random, origin.atY(range.ceiling() - 1), false, radius, config.stalactiteBluntness(), config.heightScale());
                    LargeDripstoneFeature.LargeDripstone floorDripstone = makeDripstone(
                            rockData, random, origin.atY(range.floor() + 1), true, radius, config.stalagmiteBluntness(), config.heightScale());

                    LargeDripstoneFeature.WindOffsetter windOffsetter;

                    if (ceilingDripstone.isSuitableForWind(config) && floorDripstone.isSuitableForWind(config)) {
                        windOffsetter = new LargeDripstoneFeature.WindOffsetter(origin.getY(), random, config.windSpeed());
                    } else {
                        windOffsetter = LargeDripstoneFeature.WindOffsetter.noWind();
                    }

                    boolean $$14 = ceilingDripstone.moveBackUntilBaseIsInsideStoneAndShrinkRadiusIfNecessary(level, windOffsetter);
                    boolean $$15 = floorDripstone.moveBackUntilBaseIsInsideStoneAndShrinkRadiusIfNecessary(level, windOffsetter);
                    if ($$14) {
                        ceilingDripstone.placeBlocks(level, random, windOffsetter);
                    }

                    if ($$15) {
                        floorDripstone.placeBlocks(level, random, windOffsetter);
                    }

                    return true;
                }
            } else {
                return false;
            }
        }
    }

    public static boolean isReplaceableOrLava(BlockState state, HolderSet<Block> replaceable) {
        return state.is(replaceable) || Helpers.isBlock(state, Blocks.LAVA);
    }

    private static LargeDripstoneFeature.LargeDripstone makeDripstone(RockData rockData, RandomSource random, BlockPos root, boolean pointingUp, int radius, FloatProvider bluntness,
            FloatProvider scale) {
        return new LargeDripstoneFeature.LargeDripstone(rockData, root, pointingUp, radius, bluntness.sample(random), scale.sample(random));
    }

    static final class LargeDripstone {
        private final RockData rockData;
        private BlockPos root;
        private final boolean pointingUp;
        private int radius;
        private final double bluntness;
        private final double scale;

        LargeDripstone(RockData rockData, BlockPos root, boolean pointingUp, int radius, double bluntness, double scale) {
            this.rockData = rockData;
            this.root = root;
            this.pointingUp = pointingUp;
            this.radius = radius;
            this.bluntness = bluntness;
            this.scale = scale;
        }

        private int getHeight() {
            return this.getHeightAtRadius(0.0F);
        }

        private boolean moveBackUntilBaseIsInsideStoneAndShrinkRadiusIfNecessary(WorldGenLevel level, LargeDripstoneFeature.WindOffsetter wind) {
            while (this.radius > 1) {
                BlockPos.MutableBlockPos mutablePos = this.root.mutable();
                int height = Math.min(10, this.getHeight());

                for (int y = 0; y < height; y++) {
                    /*if (level.getBlockState(mutablePos).is(Blocks.LAVA)) {
                        return false;
                    }*/

                    if (isCircleMostlyEmbeddedInStone(level, wind.offset(mutablePos), this.radius)) {
                        this.root = mutablePos;
                        return true;
                    }

                    mutablePos.move(this.pointingUp ? Direction.DOWN : Direction.UP);
                }

                this.radius /= 2;
            }

            return false;
        }

        private int getHeightAtRadius(float distance) {
            return (int) getDripstoneHeight(distance, this.radius, this.scale, this.bluntness);
        }

        /** Pre-computes height(x,z) with the random factor **/
        private int[][] buildHeightMap(RandomSource random) {
            final int r = this.radius;
            final int size = r * 2 + 1;
            int[][] map = new int[size][size];

            for (int x = -r; x <= r; x++) {
                for (int z = -r; z <= r; z++) {
                    float rootDistance = Mth.sqrt((float) (x * x + z * z));
                    int height = 0;
                    if (rootDistance > (float) r) {
                        map[x + r][z + r] = 0;
                        continue;
                    }
                    height = this.getHeightAtRadius(rootDistance);
                    if (height < 0) {
                        height = 0;
                    } else if (random.nextFloat() < 0.2F) {
                        height = (int) (height * Mth.randomBetween(random, 0.8F, 1.0F));
                    }
                    map[x + r][z + r] = height;
                }
            }
            return map;
        }

        private void placeBlocks(WorldGenLevel level, RandomSource random,
                LargeDripstoneFeature.WindOffsetter windOffsetter) {
            final int r = this.radius;
            final int size = r * 2 + 1;

            // --- 1. Pre-computed, random-adjusted height per column ---
            int[][] heightMap = this.buildHeightMap(random);

            // --- 2. Placement pass ---
            for (int x = -r; x <= r; x++) {
                for (int z = -r; z <= r; z++) {
                    int height = heightMap[x + r][z + r];
                    if (height <= 0)
                        continue; // automatically checks for root-distance due to it being baked into the map

                    BlockPos.MutableBlockPos pos = this.root.offset(x, 0, z).mutable();
                    boolean placedBlock = false;
                    int maxY = this.pointingUp
                            ? level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, pos.getX(), pos.getZ())
                            : Integer.MAX_VALUE;

                    for (int y = 0; y < height && pos.getY() < maxY; y++) {
                        BlockPos dripstonePos = windOffsetter.offset(pos);

                        if (EnvironmentHelpers.isWorldgenReplaceable(level, dripstonePos)) {

                            // Recover the un-offset column under the current dripstone
                            BlockPos underPos = dripstonePos.below();
                            BlockPos reversed = windOffsetter.reverse_offset(underPos);

                            int ix = reversed.getX() - this.root.getX();
                            int iz = reversed.getZ() - this.root.getZ();

                            int heightAtReversed = 0;
                            if (ix >= -r && ix <= r && iz >= -r && iz <= r) {
                                heightAtReversed = heightMap[ix + r][iz + r];
                            }
                            int hardenedLevels = 2;

                            boolean hardened = y > heightAtReversed - hardenedLevels;

                            level.setBlock(
                                    dripstonePos,
                                    hardened
                                            ? rockData.getRock(dripstonePos).hardened().defaultBlockState()
                                            : rockData.getRock(dripstonePos).raw().defaultBlockState(),
                                    Block.UPDATE_CLIENTS);
                            placedBlock = true;

                        } else if (placedBlock
                                && level.getBlockState(dripstonePos).is(BlockTags.NETHER_CARVER_REPLACEABLES)) {
                            break;
                        }

                        pos.move(this.pointingUp ? Direction.UP : Direction.DOWN);
                    }
                }
            }
        }

        private boolean isSuitableForWind(LargeDripstoneConfig config) {
            return this.radius >= config.minRadiusForWind() && this.bluntness >= (double) config.minBluntnessForWind();
        }

        private static boolean isCircleMostlyEmbeddedInStone(WorldGenLevel level, BlockPos pos, int radius) {
            if (EnvironmentHelpers.isWorldgenReplaceable(level, pos)) {
                return false;
            } else {
                float $$3 = 6.0F;
                float $$4 = 6.0F / (float) radius;

                for (float $$5 = 0.0F; $$5 < (float) (Math.PI * 2); $$5 += $$4) {
                    int $$6 = (int) (Mth.cos($$5) * (float) radius);
                    int $$7 = (int) (Mth.sin($$5) * (float) radius);
                    if (EnvironmentHelpers.isWorldgenReplaceable(level, pos.offset($$6, 0, $$7))) {
                        return false;
                    }
                }

                return true;
            }
        }

        private static double getDripstoneHeight(double distance, double radius, double scale, double bluntness) {
            if (distance < bluntness) {
                distance = bluntness;
            }

            double $$4 = 0.384;
            double $$5 = distance / radius * 0.384;
            double $$6 = 0.75 * Math.pow($$5, 1.3333333333333333);
            double $$7 = Math.pow($$5, 0.6666666666666666);
            double $$8 = 0.3333333333333333 * Math.log($$5);
            double $$9 = scale * ($$6 - $$7 - $$8);
            $$9 = Math.max($$9, 0.0);
            return $$9 / 0.384 * radius;
        }
    }

    static final class WindOffsetter {
        private final int originY;
        private final Vec3 windSpeed;

        WindOffsetter(int y, RandomSource random, FloatProvider windSpeed) {
            this.originY = y;
            float wind = windSpeed.sample(random);
            float $$4 = Mth.randomBetween(random, 0.0F, (float) Math.PI);
            this.windSpeed = new Vec3(Mth.cos($$4) * wind, 0.0, Mth.sin($$4) * wind);
        }

        private WindOffsetter() {
            this.originY = 0;
            this.windSpeed = null;
        }

        static LargeDripstoneFeature.WindOffsetter noWind() {
            return new LargeDripstoneFeature.WindOffsetter();
        }

        BlockPos offset(BlockPos pos) {
            if (this.windSpeed == null) {
                return pos;
            } else {
                int offset = this.originY - pos.getY();
                Vec3 scaled = this.windSpeed.scale(offset);
                return pos.offset(Mth.floor(scaled.x), 0, Mth.floor(scaled.z));
            }
        }

        // in principle for linear wind there's no need for that function,
        // but in case of nonlinear funny wind that changes Y - you'd need one
        BlockPos reverse_offset(BlockPos pos) {
            BlockPos fwd = offset(pos);
            int dx = fwd.getX() - pos.getX();
            int dz = fwd.getZ() - pos.getZ();
            return pos.offset(-dx, 0, -dz);
        }
    }
}
