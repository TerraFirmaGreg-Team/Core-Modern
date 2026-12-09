/*
 * Licensed under the EUPL, Version 1.2.
 * You may obtain a copy of the Licence at:
 * https://joinup.ec.europa.eu/collection/eupl/eupl-text-eupl-12
 */

package net.dries007.tfc.common.blocks;

import com.gregtechceu.gtceu.api.data.chemical.ChemicalHelper;
import com.gregtechceu.gtceu.common.data.GTMaterials;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.items.ItemHandlerHelper;
import org.jetbrains.annotations.Nullable;

import net.dries007.tfc.common.TFCTags;
import net.dries007.tfc.common.blockentities.BowlBlockEntity;
import net.dries007.tfc.common.blocks.devices.DeviceBlock;
import net.dries007.tfc.common.capabilities.Capabilities;
import net.dries007.tfc.common.capabilities.food.FoodCapability;
import net.dries007.tfc.common.capabilities.food.FoodTraits;
import net.dries007.tfc.common.capabilities.food.IFood;
import net.dries007.tfc.common.capabilities.glass.GlassOperation;
import net.dries007.tfc.common.capabilities.glass.GlassWorkData;
import net.dries007.tfc.util.Helpers;

public class BowlBlock extends DeviceBlock
{
    public static final VoxelShape SHAPE = box(2, 0, 2, 14, 3, 14);

    public BowlBlock(ExtendedProperties properties)
    {
        super(properties, InventoryRemoveBehavior.DROP);
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context)
    {
        return SHAPE;
    }

    @Override
    @SuppressWarnings("deprecation")
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult)
    {
        if (level.getBlockEntity(pos) instanceof BowlBlockEntity bowl)
        {
            final var inv = Helpers.getCapability(bowl, Capabilities.ITEM);
            if (inv != null)
            {
                final ItemStack held = player.getItemInHand(hand);
                final ItemStack current = inv.getStackInSlot(0);
                final GlassWorkData data = GlassWorkData.get(held);
                if (data != null && !data.getBatch().isEmpty())
                {
                    final GlassOperation op = GlassOperation.getByPowder(current);
                    if (op != null)
                    {
                        GlassWorkData.apply(held, op);
						inv.extractItem(0, 1, false);
                        Helpers.playSound(level, pos, SoundEvents.SAND_PLACE);
                        player.getCooldowns().addCooldown(held.getItem(), 10);
                        return InteractionResult.sidedSuccess(level.isClientSide);
                    }
                    return InteractionResult.PASS;
                }
                if (held.isEmpty() && hand == InteractionHand.MAIN_HAND)
                {
                    ItemStack extracted = inv.extractItem(0, player.isShiftKeyDown() ? 64 : 1, false);
                    if (!extracted.isEmpty())
                    {
                        ItemHandlerHelper.giveItemToPlayer(player, extracted);
                        Helpers.playSound(level, pos, SoundEvents.SAND_PLACE);
                        return InteractionResult.sidedSuccess(level.isClientSide);
                    }
                }
                if (BowlBlockEntity.isValidPowder(held))
                {
                    int beforeCount = held.getCount();
                    ItemStack remainder = Helpers.insertAllSlots(inv, held);
                    if (remainder.getCount() != beforeCount)
                    {
                        player.setItemInHand(hand, remainder);
                        Helpers.playSound(level, pos, SoundEvents.SAND_PLACE);
                        return InteractionResult.sidedSuccess(level.isClientSide);
                    }
                }
                if (Helpers.isItem(held, TFCTags.Items.CAN_BE_SALTED) && ChemicalHelper.getMaterialStack(current).material() == GTMaterials.Salt)
                {
                    final @Nullable IFood food = FoodCapability.get(held);
                    if (food != null && !food.hasTrait(FoodTraits.SALTED))
                    {
                        final int toSalt = Math.min(held.getCount(), current.getCount());
                        final ItemStack salted = held.split(toSalt);
                        FoodCapability.applyTrait(salted, FoodTraits.SALTED);
                        ItemHandlerHelper.giveItemToPlayer(player, salted);
						inv.extractItem(0, toSalt, false);
                        Helpers.playSound(level, pos, SoundEvents.SAND_PLACE);
                        return InteractionResult.sidedSuccess(level.isClientSide);
                    }
                }
            }
        }
        return InteractionResult.PASS;
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, BlockGetter level, BlockPos pos, Player player)
    {

        if (this == TFCBlocks.WOODEN_BOWL.get())
        {
            return new ItemStack(Items.BOWL);
        }
        return super.getCloneItemStack(state, target, level, pos, player);
    }
}
