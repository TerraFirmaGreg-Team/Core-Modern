package su.terrafirmagreg.core.common.block;

import org.jetbrains.annotations.Nullable;

import com.gregtechceu.gtceu.api.multiblock.pattern.IStructureChangeIgnored;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

import su.terrafirmagreg.core.common.tfgt.machine.multiblock.electric.DynamicTankMachine;

/**
 * Generic wall for the faces of the Dynamic Tank.
 * Once formed it takes the casing tier of the tank like a part and the same appearance so the CTM connects with the edges.
 */

public class DynamicTankWallBlock extends Block implements IStructureChangeIgnored {

    // 0 is not formed and the casing is tier + 1
    public static final IntegerProperty TANK_TIER = IntegerProperty.create("tank_tier", 0, DynamicTankMachine.TIERS.size());

    public DynamicTankWallBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(TANK_TIER);
    }

    @Override
    public BlockState getAppearance(BlockState state, BlockAndTintGetter level, BlockPos pos, Direction side,
            @Nullable BlockState queryState, @Nullable BlockPos queryPos) {
        int tier = state.getValue(TANK_TIER);
        if (tier > 0)
            return DynamicTankMachine.TIERS.get(tier - 1).casing().get().defaultBlockState();
        return state;
    }
}
