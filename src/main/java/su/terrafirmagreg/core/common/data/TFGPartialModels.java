package su.terrafirmagreg.core.common.data;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import com.simibubi.create.AllPartialModels;

import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;

import su.terrafirmagreg.core.TFGCore;

public class TFGPartialModels {
    // Girders, Struts, and Trusses
    private static final Map<String, PartialModel[]> SEGMENT_MODELS = new HashMap<>();
    private static final Map<String, EnumMap<Direction, PartialModel>> BRACKET_MODELS = new HashMap<>();

    private static volatile Map<Block, PartialModel[]> SEGMENT_MODELS_BY_BLOCK;
    private static volatile Map<Block, EnumMap<Direction, PartialModel>> BRACKET_MODELS_BY_BLOCK;

    // Steam engines
    public static final PartialModel TITANIUM_FLYWHEEL = block("steampowered", "titanium_flywheel/wheel");
    public static final PartialModel TITANIUM_FLYWHEEL_UPPER_ROTATING = block("steampowered", "titanium_flywheel/upper_rotating_connector");
    public static final PartialModel TITANIUM_FLYWHEEL_LOWER_ROTATING = block("steampowered", "titanium_flywheel/lower_rotating_connector");
    public static final PartialModel TITANIUM_FLYWHEEL_UPPER_SLIDING = block("steampowered", "titanium_flywheel/upper_sliding_connector");
    public static final PartialModel TITANIUM_FLYWHEEL_LOWER_SLIDING = block("steampowered", "titanium_flywheel/lower_sliding_connector");

    // Combustion generators
    public static final PartialModel ENGINE_PISTONS_0 = block("generators/pistons/pistons_0");
    public static final PartialModel ENGINE_PISTONS_1 = block("generators/pistons/pistons_1");
    public static final PartialModel ENGINE_PISTONS_2 = block("generators/pistons/pistons_2");
    public static final PartialModel ENGINE_PISTONS_3 = block("generators/pistons/pistons_3");
    public static final PartialModel ENGINE_PISTONS_4 = block("generators/pistons/pistons_4");
    public static final PartialModel ENGINE_PISTONS_VERTICAL_0 = block("generators/pistons/vertical_0");
    public static final PartialModel ENGINE_PISTONS_VERTICAL_1 = block("generators/pistons/vertical_1");
    public static final PartialModel ENGINE_PISTONS_VERTICAL_2 = block("generators/pistons/vertical_2");
    public static final PartialModel ENGINE_PISTONS_VERTICAL_3 = block("generators/pistons/vertical_3");
    public static final PartialModel ENGINE_PISTONS_VERTICAL_4 = block("generators/pistons/vertical_4");

    public static void init() {
    }

    private static final String[] GIRDER_VARIANTS = {
            "girder/beam/tin_alloy",
            "girder/beam/brass",
            "girder/beam/wrought_iron",
            "girder/beam/copper",
            "girder/beam/zinc",
            "girder/truss/tin_alloy",
            "girder/truss/brass",
            "girder/truss/wrought_iron",
            "girder/truss/copper",
            "girder/truss/steel",
            "girder/truss/zinc",
            "girder/wood/tin_alloy_brace",
            "girder/wood/brass_brace",
            "girder/wood/metal_brace",
            "girder/wood/copper_brace",
            "girder/wood/zinc_brace",
            "girder/wood/rope_brace"
    };

    private static final String[] BEAM_GIRDER_VARIANTS = {
            "girder/beam/tin_alloy",
            "girder/beam/brass",
            "girder/beam/wrought_iron",
            "girder/beam/copper",
            "girder/beam/zinc",
            "girder/wood/tin_alloy_brace",
            "girder/wood/brass_brace",
            "girder/wood/metal_brace",
            "girder/wood/copper_brace",
            "girder/wood/zinc_brace",
            "girder/wood/rope_brace"
    };

    static {
        for (String variant : GIRDER_VARIANTS) {
            SEGMENT_MODELS.put(variant, new PartialModel[] {
                    block(variant + "/segment_middle"),
                    block(variant + "/segment_top"),
                    block(variant + "/segment_bottom"),
                    block(variant + "/segment_middle_alt")
            });

            EnumMap<Direction, PartialModel> brackets = new EnumMap<>(Direction.class);
            brackets.put(Direction.EAST, block(variant + "/bracket_east"));
            brackets.put(Direction.WEST, block(variant + "/bracket_west"));
            brackets.put(Direction.NORTH, block(variant + "/bracket_north"));
            brackets.put(Direction.SOUTH, block(variant + "/bracket_south"));
            BRACKET_MODELS.put(variant, brackets);
        }
    }

    private static final Map<String, Map<String, PartialModel>> BEAM_GIRDER_CT_POLES = new HashMap<>();
    private static volatile Map<Block, Map<String, PartialModel>> BEAM_GIRDER_CT_POLES_BY_BLOCK;

    static {
        for (String variant : BEAM_GIRDER_VARIANTS) {
            Map<String, PartialModel> poles = new HashMap<>();
            poles.put("top", block(variant + "/block_pole_top"));
            poles.put("middle", block(variant + "/block_pole_middle"));
            poles.put("bottom", block(variant + "/block_pole_bottom"));
            BEAM_GIRDER_CT_POLES.put(variant, poles);
        }
    }

    @Nullable
    public static PartialModel getMetalGirderConnectedPole(Block girderBlock, String key) {
        Map<Block, Map<String, PartialModel>> result = BEAM_GIRDER_CT_POLES_BY_BLOCK;
        if (result == null) {
            result = buildBlockMap(BEAM_GIRDER_CT_POLES);
            BEAM_GIRDER_CT_POLES_BY_BLOCK = result;
        }
        Map<String, PartialModel> poles = result.get(girderBlock);
        if (poles == null)
            return null;
        return poles.get(key);
    }

    private static Map<Block, PartialModel[]> segmentModelsByBlock() {
        Map<Block, PartialModel[]> result = SEGMENT_MODELS_BY_BLOCK;
        if (result == null) {
            result = buildBlockMap(SEGMENT_MODELS);
            SEGMENT_MODELS_BY_BLOCK = result;
        }
        return result;
    }

    private static Map<Block, EnumMap<Direction, PartialModel>> bracketModelsByBlock() {
        Map<Block, EnumMap<Direction, PartialModel>> result = BRACKET_MODELS_BY_BLOCK;
        if (result == null) {
            result = buildBlockMap(BRACKET_MODELS);
            BRACKET_MODELS_BY_BLOCK = result;
        }
        return result;
    }

    private static <V> Map<Block, V> buildBlockMap(Map<String, V> source) {
        Map<Block, V> map = new IdentityHashMap<>();
        for (var entry : source.entrySet()) {
            ResourceLocation id = TFGCore.id(entry.getKey());
            BuiltInRegistries.BLOCK.getOptional(id).ifPresent(block -> map.put(block, entry.getValue()));
        }
        return map;
    }

    @Nullable
    public static PartialModel getSegmentModel(Block girderBlock, PartialModel original) {
        PartialModel[] models = segmentModelsByBlock().get(girderBlock);
        if (models == null)
            return null;

        if (original == AllPartialModels.GIRDER_SEGMENT_MIDDLE)
            return models[0];
        if (original == AllPartialModels.GIRDER_SEGMENT_TOP)
            return models[1];
        if (original == AllPartialModels.GIRDER_SEGMENT_BOTTOM)
            return models[2];

        return null;
    }

    @Nullable
    public static PartialModel getBracketModel(Block girderBlock, Direction direction) {
        EnumMap<Direction, PartialModel> brackets = bracketModelsByBlock().get(girderBlock);
        if (brackets == null)
            return null;

        return brackets.get(direction);
    }

    @Nullable
    public static PartialModel getAltMiddleModel(Block girderBlock) {
        PartialModel[] models = segmentModelsByBlock().get(girderBlock);
        if (models == null)
            return null;

        return models[3];
    }

    private static PartialModel block(String path) {
        return PartialModel.of(TFGCore.id("block/" + path));
    }

    private static PartialModel block(String namespace, String path) {
        return PartialModel.of(ResourceLocation.fromNamespaceAndPath(namespace, "block/" + path));
    }
}
