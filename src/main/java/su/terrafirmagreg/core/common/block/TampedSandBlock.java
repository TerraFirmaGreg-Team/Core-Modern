package su.terrafirmagreg.core.common.block;

import com.therighthon.rnr.common.block.TampedHeightBlock;

import net.minecraft.world.level.block.state.BlockBehaviour;

public class TampedSandBlock extends TampedHeightBlock {
    public TampedSandBlock(BlockBehaviour.Properties pProperties) {
        super(pProperties.speedFactor(0.9F));
    }
}
