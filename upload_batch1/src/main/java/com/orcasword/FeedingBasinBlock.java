package com.orcasword;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class FeedingBasinBlock extends BaseEntityBlock {
    public static final MapCodec<FeedingBasinBlock> CODEC = simpleCodec(FeedingBasinBlock::new);
    private static final VoxelShape SHAPE = Shapes.or(
            box(1.0D, 0.0D, 1.0D, 15.0D, 3.0D, 15.0D),
            box(0.0D, 3.0D, 0.0D, 16.0D, 10.0D, 16.0D));

    public FeedingBasinBlock(Properties props) {
        super(props);
    }

    /** 0 = 基础盆，1 = 海晶盆，2 = 深渊盆，3 = 鲸落盆（不设上限）。 */
    public static int tierOf(net.minecraft.world.level.block.Block block) {
        if (block == OrcaSwordMod.FEEDING_BASIN_4.get()) {
            return 3;
        }
        if (block == OrcaSwordMod.FEEDING_BASIN_3.get()) {
            return 2;
        }
        if (block == OrcaSwordMod.FEEDING_BASIN_2.get()) {
            return 1;
        }
        return 0;
    }

    public static int tierOf(BlockState state) {
        return tierOf(state.getBlock());
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FeedingBasinBlockEntity(pos, state);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof FeedingBasinBlockEntity basin)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!stack.isEmpty() && stack.has(DataComponents.FOOD)) {
            if (level.isClientSide) {
                return ItemInteractionResult.SUCCESS;
            }
            if (basin.getFood().isEmpty()) {
                String foodName = stack.getHoverName().getString();
                basin.setFood(stack.copyWithCount(1));
                stack.shrink(1);
                level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.6F, 1.2F);
                player.displayClientMessage(
                        Component.literal("喂食盆已放入: " + foodName), true);
                return ItemInteractionResult.SUCCESS;
            }
            player.displayClientMessage(Component.literal("喂食盆里还有食物没收"), true);
            return ItemInteractionResult.SUCCESS;
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof FeedingBasinBlockEntity basin)) {
            return InteractionResult.PASS;
        }
        if (basin.getFood().isEmpty()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            ItemStack out = basin.getFood();
            basin.setFood(ItemStack.EMPTY);
            if (!player.getInventory().add(out)) {
                player.drop(out, false);
            }
            level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.6F, 0.9F);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        BlockEntity be = level.getBlockEntity(pos);
        if (!level.isClientSide && be instanceof FeedingBasinBlockEntity basin && !basin.getFood().isEmpty()) {
            popResource(level, pos, basin.getFood());
            basin.setFood(ItemStack.EMPTY);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }
}