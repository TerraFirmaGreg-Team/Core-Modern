package su.terrafirmagreg.core.common.block.appliances;

import javax.annotation.Nullable;

import com.simibubi.create.content.kinetics.mechanicalArm.ArmItem;

import net.dries007.tfc.client.particle.TFCParticles;
import net.dries007.tfc.common.TFCTags;
import net.dries007.tfc.common.blockentities.FirepitBlockEntity;
import net.dries007.tfc.common.blocks.ExtendedProperties;
import net.dries007.tfc.common.blocks.TFCBlocks;
import net.dries007.tfc.common.blocks.devices.FirepitBlock;
import net.dries007.tfc.common.blocks.devices.IBellowsConsumer;
import net.dries007.tfc.common.capabilities.size.IItemSize;
import net.dries007.tfc.common.capabilities.size.Size;
import net.dries007.tfc.common.capabilities.size.Weight;
import net.dries007.tfc.common.items.Powder;
import net.dries007.tfc.common.items.TFCItems;
import net.dries007.tfc.util.Fuel;
import net.dries007.tfc.util.Helpers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.items.ItemHandlerHelper;

import su.terrafirmagreg.core.client.renderer.CookingApplianceBlockEntityRenderer;
import su.terrafirmagreg.core.common.blockentity.appliances.CeramicPotBlockEntity;
import su.terrafirmagreg.core.common.blockentity.appliances.CookingApplianceBlockEntity;
import su.terrafirmagreg.core.common.data.TFGBlockEntities;
import su.terrafirmagreg.core.common.data.TFGSounds;
import su.terrafirmagreg.core.common.data.blocks.TFGBlocks;

@SuppressWarnings("deprecation")
public class CeramicPotBlock extends CookingApplianceBlock implements IBellowsConsumer, IItemSize {

    private static final VoxelShape SHAPE = Shapes.or(box(3, 0, 3, 13, 7, 13));
    private static final VoxelShape FIREPIT_SHAPE = Shapes.or(FirepitBlock.BASE_SHAPE, box(2, 0, 2, 14, 13.4, 14));

    public static final BooleanProperty FIREPIT = BooleanProperty.create("firepit");
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    public CeramicPotBlock(ExtendedProperties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FIREPIT, false).setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(FIREPIT, LIT));
    }

    @Override
    public BlockState updateShape(BlockState state, Direction facing, BlockState facingState, LevelAccessor level, BlockPos currentPos, BlockPos facingPos) {
        if (facing == Direction.DOWN && !state.canSurvive(level, currentPos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, facing, facingState, level, currentPos, facingPos);
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        return state.getOptionalValue(FIREPIT).orElse(false)
                ? below.isFaceSturdy(level, pos.below(), Direction.UP)
                : super.canSurvive(state, level, pos);
    }

    public static InteractionResult tryPlaceInFirepit(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState oldState = level.getBlockState(pos);

        if (!(oldState.getBlock() instanceof FirepitBlock) || !(level.getBlockEntity(pos) instanceof FirepitBlockEntity firepit))
            return InteractionResult.PASS;
        if (context.getPlayer() == null || !context.getPlayer().mayBuild())
            return InteractionResult.FAIL;
        if (level.isClientSide)
            return InteractionResult.SUCCESS;

        CompoundTag fireData = new CompoundTag();
        firepit.saveAdditional(fireData);
        ItemStack[] saved = new ItemStack[4];
        for (int i = 0; i < saved.length; i++) {
            saved[i] = firepit.getInventory().getStackInSlot(i).copy();
            firepit.getInventory().setStackInSlot(i, ItemStack.EMPTY);
        }

        firepit.ejectInventory();
        firepit.setAsh(0);
        BlockState state = TFGBlocks.CERAMIC_POT.get().defaultBlockState().setValue(FIREPIT, true).setValue(LIT, oldState.getValue(FirepitBlock.LIT))
                .setValue(FACING, context.getHorizontalDirection().getOpposite());

        level.setBlock(pos, state, 3);

        if (level.getBlockEntity(pos) instanceof CeramicPotBlockEntity pot) {
            CompoundTag itemData = context.getItemInHand().getTagElement(Helpers.BLOCK_ENTITY_TAG);
            if (itemData != null)
                pot.loadAdditional(itemData.copy());
            for (int i = 0; i < saved.length; i++)
                pot.getFuelInventory().setStackInSlot(i, saved[i]);
            pot.copyFirepit(fireData);
            Helpers.playPlaceSound(level, pos, state);
            if (!context.getPlayer().isCreative())
                context.getItemInHand().shrink(1);
            return InteractionResult.CONSUME;
        }

        for (ItemStack stack : saved)
            if (!stack.isEmpty())
                Helpers.spawnItem(level, pos, stack);
        return InteractionResult.FAIL;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        var heldItem = player.getItemInHand(hand);
        if (player.isSpectator() || (!heldItem.isEmpty() && heldItem.getItem() instanceof ArmItem)) {
            return InteractionResult.FAIL;
        }

        if (state.getValue(FIREPIT)) {
            if (level.getBlockEntity(pos) instanceof CeramicPotBlockEntity pot) {
                if (player.isShiftKeyDown() && heldItem.isEmpty() && !state.getValue(LIT) && pot.getAsh() > 0) {
                    if (!level.isClientSide) {
                        ItemHandlerHelper.giveItemToPlayer(player, new ItemStack(TFCItems.POWDERS.get(Powder.WOOD_ASH).get(), pot.getAsh()));
                        pot.setAsh(0);
                    }
                    return InteractionResult.sidedSuccess(level.isClientSide);
                }
                if (!player.isShiftKeyDown() && !heldItem.isEmpty() && Fuel.get(heldItem) != null && Helpers.isItem(heldItem.getItem(), TFCTags.Items.FIREPIT_FUEL)) {
                    var fuel = pot.getFuelInventory();
                    for (int i = CeramicPotBlockEntity.SLOT_FUEL_CONSUME; i <= CeramicPotBlockEntity.SLOT_FUEL_INPUT; i++) {
                        if (fuel.getStackInSlot(i).isEmpty()) {
                            if (!level.isClientSide) {
                                fuel.setStackInSlot(i, player.isCreative() ? heldItem.copyWithCount(1) : heldItem.split(1));
                                Helpers.playPlaceSound(level, pos, SoundType.WOOD);
                                pot.markForSync();
                            }
                            return InteractionResult.sidedSuccess(level.isClientSide);
                        }
                    }
                }
            }
        }
        return super.use(state, level, pos, player, hand, hit);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {

        if (level.getBlockEntity(pos) instanceof CookingApplianceBlockEntity be) {
            if (state.getValue(FIREPIT) && state.getValue(LIT)) {
                double x = pos.getX() + 0.5;
                double y = pos.getY() + 0.8D;
                double z = pos.getZ() + 0.5;

                if (random.nextInt(10) == 0) {
                    level.playLocalSound(x, y, z, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, 0.5F + random.nextFloat(), random.nextFloat() * 0.7F + 0.6F, false);
                }
                for (int i = 0; i < random.nextInt(4); i++) {
                    level.addParticle(TFCParticles.SMOKE_0.get(), x + Helpers.triangle(random) * 0.5f, y + random.nextDouble(), z + Helpers.triangle(random) * 0.5f, 0, 0.02D, 0);
                }
                if (random.nextInt(6) == 1) {
                    level.addParticle(TFCParticles.SMOKE_1.get(), x + Helpers.triangle(random) * 0.5f, y + random.nextDouble(), z + Helpers.triangle(random) * 0.5f, 0, 0.02D, 0);
                }
            }

            // Cooking Effects.
            float fluidLevel = CookingApplianceBlockEntityRenderer.getHighestFluidLevel(be);
            int cookTime = be.getCookingTicks();
            int maxCookTime = be.getMaxDuration();
            float temperature = be.getTemperature();
            float volume = random.nextFloat() * 0.8f;

            double cookX = pos.getX() + 0.3F + (random.nextFloat() * 0.3F);
            double cookY = pos.getY() + fluidLevel + (random.nextFloat() * 0.1F);
            double cookZ = pos.getZ() + 0.3F + (random.nextFloat() * 0.3F);

            if (cookTime > 10 && (maxCookTime - cookTime) > 30) {
                if (random.nextInt(10) == 0) {
                    if (temperature > 0) {
                        level.playLocalSound(cookX, cookY, cookZ, TFGSounds.COOKING.getMainEvent(), SoundSource.BLOCKS, volume, random.nextFloat() * 0.7F + 0.1F, false);
                    } else {
                        level.playLocalSound(cookX, cookY, cookZ, SoundEvents.WATER_AMBIENT, SoundSource.BLOCKS, volume + 0.2F, random.nextFloat() * 0.7F + 1.5F, false);
                    }
                }

                // Only render steam particles if the pot is hot.
                if (temperature > 100) {
                    if (random.nextInt(5) == 0 && !state.getValue(FIREPIT)) {
                        level.addParticle(TFCParticles.SMOKE_0.get(), cookX + Helpers.triangle(random) * 0.5f, cookY + random.nextDouble(), cookZ + Helpers.triangle(random) * 0.5f, 0, 0.02D, 0);
                    }
                    if (random.nextInt(5) == 0) {
                        level.addParticle(TFCParticles.STEAM.get(), cookX, cookY + (random.nextFloat() * 0.5F), cookZ, 0, 0.04D, 0);
                    }
                }

                int bubbleChance = random.nextInt(2);
                for (int i = 0; i < bubbleChance; i++) {
                    level.addParticle(TFCParticles.BUBBLE.get(), false, cookX, cookY, cookZ, 0, 0.05D, 0);
                }
            }
        }
    }

    @Nullable
    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (type == TFGBlockEntities.CERAMIC_POT.get()) {
            return (BlockEntityTicker<T>) (level.isClientSide
                    ? (BlockEntityTicker<CeramicPotBlockEntity>) CookingApplianceBlockEntity::clientTick
                    : (BlockEntityTicker<CeramicPotBlockEntity>) CeramicPotBlockEntity::serverTick);
        }
        return null;
    }

    // Break instantly if crouching.
    @Override
    public float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        if (player.isCrouching() || player.isShiftKeyDown()) {
            return 1.0F;
        }
        return super.getDestroyProgress(state, player, level, pos);
    }

    @Override
    public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity, ItemStack tool) {
        super.playerDestroy(level, player, pos, state, blockEntity, tool);
        if (!level.isClientSide && state.getValue(CeramicPotBlock.FIREPIT)) {
            level.setBlockAndUpdate(pos, TFCBlocks.FIREPIT.get().defaultBlockState()
                    .setValue(FirepitBlock.LIT, state.getValue(CeramicPotBlock.LIT)));
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moving) {
        if (!state.is(replacement.getBlock()) && level.getBlockEntity(pos) instanceof CeramicPotBlockEntity pot) {
            if (state.getValue(CeramicPotBlock.FIREPIT)) {
                pot.dropFirepitContents();
            }
        }
        super.onRemove(state, level, pos, replacement, moving);
    }

    @Override
    public Size getSize(ItemStack stack) {
        return Size.HUGE;
    }

    @Override
    public Weight getWeight(ItemStack stack) {
        // Sets the weight to very heavy if it contains anything. Like large vessels and barrels.
        return stack.getTag() == null ? Weight.HEAVY : Weight.VERY_HEAVY;
    }

    @SuppressWarnings("deprecation")
    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getOptionalValue(FIREPIT).orElse(false) ? FIREPIT_SHAPE : SHAPE;
    }

    @Override
    public boolean canAcceptAir(Level level, BlockPos pos, BlockState state) {
        return state.getOptionalValue(FIREPIT).orElse(false) && IBellowsConsumer.super.canAcceptAir(level, pos, state);
    }

    @Override
    public void intakeAir(Level level, BlockPos pos, BlockState state, int amount) {
        if (state.getOptionalValue(FIREPIT).orElse(false)) {
            level.getBlockEntity(pos, TFGBlockEntities.CERAMIC_POT.get()).ifPresent(cpbe -> cpbe.intakeAir(amount));
        }
    }
}
