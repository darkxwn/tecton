package io.github.darkxwn.tecton.item;

import io.github.darkxwn.tecton.item.component.WrenchMode;
import io.github.darkxwn.tecton.platform.Services;
import io.github.darkxwn.tecton.registry.ModDataComponents;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.piston.PistonHeadBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SideChainPart;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.state.properties.StairsShape;

/**
 * Survival builder's wrench with three modes ({@link WrenchMode}): Rotate, Flip (Top/Bottom),
 * and Shape (stair corner shape). Double chests split into independent single chests on rotation
 * while preserving inventories.
 */
public class WrenchItem extends Item {
    private static final int PRESERVE_SHAPE_FLAGS =
            Block.UPDATE_NEIGHBORS | Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final int SHAPE_ONLY_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    public WrenchItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    public static WrenchMode getMode(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.WRENCH_MODE.get(), WrenchMode.ROTATE);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        return cycleMode(level, player, player.getItemInHand(hand));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }

        Level level = context.getLevel();
        ItemStack stack = context.getItemInHand();

        if (player.isShiftKeyDown()) {
            return cycleMode(level, player, stack);
        }

        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        if (!isWrenchTarget(level, pos, state)) {
            return InteractionResult.PASS;
        }

        if (!player.mayBuild() || !level.mayInteract(player, pos)) {
            return InteractionResult.FAIL;
        }

        WrenchMode mode = getMode(stack);
        TransformResult result = computeTransform(level, pos, state, mode, player);
        if (result == null) {
            if (!supportsAnyMode(state)) {
                return InteractionResult.PASS;
            }
            if (!level.isClientSide()) {
                player.sendOverlayMessage(
                        Component.translatable("message.tecton.wrench.mode_not_applicable")
                                .withStyle(ChatFormatting.YELLOW)
                );
            }
            return InteractionResult.FAIL;
        }

        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        if (!(level instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.PASS;
        }

        if (!Services.PLATFORM.canBreakBlock(serverLevel, serverPlayer, pos, state, serverLevel.getBlockEntity(pos))) {
            return InteractionResult.FAIL;
        }

        applyTransform(serverLevel, pos, state, result);

        SoundType sound = result.nextState().getSoundType();
        serverLevel.playSound(null, pos, SoundEvents.ITEM_FRAME_ROTATE_ITEM, SoundSource.PLAYERS, 0.7F, 1.15F);
        serverLevel.playSound(null, pos, sound.getPlaceSound(), SoundSource.BLOCKS, 0.35F, sound.getPitch() * 1.1F);
        return InteractionResult.SUCCESS;
    }

    private static InteractionResult cycleMode(Level level, Player player, ItemStack stack) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        WrenchMode nextMode = getMode(stack).next();
        stack.set(ModDataComponents.WRENCH_MODE.get(), nextMode);

        float pitch = switch (nextMode) {
            case ROTATE -> 1.15F;
            case FLIP -> 0.95F;
            case SHAPE -> 0.8F;
        };
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.COMPARATOR_CLICK, SoundSource.PLAYERS, 0.5F, pitch);

        player.sendOverlayMessage(
                Component.translatable(
                        "message.tecton.wrench.mode_changed",
                        Component.translatable(nextMode.translationKey()).withStyle(ChatFormatting.AQUA)
                ).withStyle(ChatFormatting.WHITE)
        );
        return InteractionResult.SUCCESS;
    }

    public static boolean shouldInterceptBlockUse(Level level, BlockPos pos, BlockState state) {
        return isWrenchTarget(level, pos, state) && supportsAnyMode(state);
    }

    private static boolean isWrenchTarget(Level level, BlockPos pos, BlockState state) {
        if (state.isAir() || state.getBlock() instanceof LiquidBlock || state.getDestroySpeed(level, pos) < 0.0F) {
            return false;
        }
        if (state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)
                || state.getBlock() instanceof BedBlock
                || state.getBlock() instanceof PistonHeadBlock) {
            return false;
        }
        return !state.hasProperty(BlockStateProperties.EXTENDED)
                || !Boolean.TRUE.equals(state.getValue(BlockStateProperties.EXTENDED));
    }

    private static boolean supportsAnyMode(BlockState state) {
        if (state.getBlock() instanceof ChestBlock) {
            return true;
        }
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)
                || state.hasProperty(BlockStateProperties.FACING)
                || state.hasProperty(BlockStateProperties.FACING_HOPPER)
                || state.hasProperty(BlockStateProperties.AXIS)
                || state.hasProperty(BlockStateProperties.HALF)
                || state.hasProperty(BlockStateProperties.STAIRS_SHAPE)) {
            return true;
        }
        return state.hasProperty(BlockStateProperties.SLAB_TYPE)
                && state.getValue(BlockStateProperties.SLAB_TYPE) != SlabType.DOUBLE;
    }

    private static TransformResult computeTransform(
            Level level,
            BlockPos pos,
            BlockState state,
            WrenchMode mode,
            Player player
    ) {
        return switch (mode) {
            case ROTATE -> computeRotate(level, pos, state, player);
            case FLIP -> computeFlip(level, pos, state, player);
            case SHAPE -> computeShape(state);
        };
    }

    private static TransformResult computeRotate(Level level, BlockPos pos, BlockState state, Player player) {
        if (state.getBlock() instanceof ChestBlock) {
            Direction nextFacing = state.getValue(ChestBlock.FACING).getClockWise();
            BlockState rotated = state
                    .setValue(ChestBlock.FACING, nextFacing)
                    .setValue(ChestBlock.TYPE, ChestType.SINGLE);
            return new TransformResult(rotated, Block.UPDATE_ALL);
        }

        int flags = state.hasProperty(BlockStateProperties.STAIRS_SHAPE) ? PRESERVE_SHAPE_FLAGS : Block.UPDATE_ALL;

        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            BlockState next = nextValidHorizontalFacing(level, pos, state, BlockStateProperties.HORIZONTAL_FACING);
            if (next != null) {
                if (next.hasProperty(BlockStateProperties.SIDE_CHAIN_PART)) {
                    next = next.setValue(BlockStateProperties.SIDE_CHAIN_PART, SideChainPart.UNCONNECTED);
                }
                return new TransformResult(next, flags);
            }
            return null;
        }

        if (state.hasProperty(BlockStateProperties.FACING_HOPPER)) {
            Direction current = state.getValue(BlockStateProperties.FACING_HOPPER);
            Direction start = current.getAxis().isHorizontal() ? current : player.getDirection().getCounterClockWise();
            BlockState next = findSurvivingDirection(level, pos, state, BlockStateProperties.FACING_HOPPER, start, true);
            return next != null ? new TransformResult(next, flags) : null;
        }

        if (state.hasProperty(BlockStateProperties.FACING)) {
            Direction current = state.getValue(BlockStateProperties.FACING);
            Direction start = current.getAxis().isHorizontal() ? current : Direction.WEST;
            BlockState next = findSurvivingDirection(level, pos, state, BlockStateProperties.FACING, start, true);
            if (next == null) {
                next = findSurvivingDirection(level, pos, state, BlockStateProperties.FACING, current, false);
            }
            return next != null ? new TransformResult(next, flags) : null;
        }

        if (state.hasProperty(BlockStateProperties.AXIS)) {
            Direction.Axis nextAxis = switch (state.getValue(BlockStateProperties.AXIS)) {
                case Y -> Direction.Axis.X;
                case X -> Direction.Axis.Z;
                case Z -> Direction.Axis.Y;
            };
            BlockState next = state.setValue(BlockStateProperties.AXIS, nextAxis);
            return next.canSurvive(level, pos) ? new TransformResult(next, Block.UPDATE_ALL) : null;
        }

        return null;
    }

    private static TransformResult computeFlip(Level level, BlockPos pos, BlockState state, Player player) {
        if (state.hasProperty(BlockStateProperties.SLAB_TYPE)) {
            SlabType current = state.getValue(BlockStateProperties.SLAB_TYPE);
            if (current == SlabType.DOUBLE) {
                return null;
            }
            SlabType next = current == SlabType.BOTTOM ? SlabType.TOP : SlabType.BOTTOM;
            return new TransformResult(state.setValue(BlockStateProperties.SLAB_TYPE, next), Block.UPDATE_ALL);
        }

        if (state.hasProperty(BlockStateProperties.HALF)) {
            Half next = state.getValue(BlockStateProperties.HALF) == Half.BOTTOM ? Half.TOP : Half.BOTTOM;
            BlockState flipped = state.setValue(BlockStateProperties.HALF, next);
            if (!flipped.canSurvive(level, pos)) {
                return null;
            }
            int flags = state.hasProperty(BlockStateProperties.STAIRS_SHAPE) ? PRESERVE_SHAPE_FLAGS : Block.UPDATE_ALL;
            return new TransformResult(flipped, flags);
        }

        if (state.hasProperty(BlockStateProperties.FACING)) {
            Direction current = state.getValue(BlockStateProperties.FACING);
            Direction primary = current == Direction.UP ? Direction.DOWN : Direction.UP;
            BlockState candidate = state.setValue(BlockStateProperties.FACING, primary);
            if (candidate.canSurvive(level, pos) && candidate != state) {
                return new TransformResult(candidate, Block.UPDATE_ALL);
            }
            Direction fallback = primary.getOpposite();
            BlockState fallbackState = state.setValue(BlockStateProperties.FACING, fallback);
            if (fallbackState.canSurvive(level, pos) && fallbackState != state) {
                return new TransformResult(fallbackState, Block.UPDATE_ALL);
            }
            return null;
        }

        if (state.hasProperty(BlockStateProperties.FACING_HOPPER)) {
            Direction current = state.getValue(BlockStateProperties.FACING_HOPPER);
            Direction next = current == Direction.DOWN ? player.getDirection() : Direction.DOWN;
            BlockState flipped = state.setValue(BlockStateProperties.FACING_HOPPER, next);
            return flipped.canSurvive(level, pos) ? new TransformResult(flipped, Block.UPDATE_ALL) : null;
        }

        return null;
    }

    private static TransformResult computeShape(BlockState state) {
        if (!state.hasProperty(BlockStateProperties.STAIRS_SHAPE)) {
            return null;
        }
        StairsShape[] shapes = StairsShape.values();
        StairsShape next = shapes[(state.getValue(BlockStateProperties.STAIRS_SHAPE).ordinal() + 1) % shapes.length];
        return new TransformResult(state.setValue(BlockStateProperties.STAIRS_SHAPE, next), SHAPE_ONLY_FLAGS);
    }

    private static BlockState nextValidHorizontalFacing(
            Level level,
            BlockPos pos,
            BlockState state,
            EnumProperty<Direction> property
    ) {
        Direction current = state.getValue(property);
        return findSurvivingDirection(level, pos, state, property, current, true);
    }

    private static BlockState findSurvivingDirection(
            Level level,
            BlockPos pos,
            BlockState state,
            EnumProperty<Direction> property,
            Direction start,
            boolean horizontalOnly
    ) {
        if (horizontalOnly) {
            Direction candidateDir = start;
            for (int i = 0; i < 4; i++) {
                candidateDir = candidateDir.getClockWise();
                if (property.getPossibleValues().contains(candidateDir) && candidateDir != state.getValue(property)) {
                    BlockState candidate = state.setValue(property, candidateDir);
                    if (candidate.canSurvive(level, pos)) {
                        return candidate;
                    }
                }
            }
            return null;
        }

        Direction[] values = Direction.values();
        int startIndex = start.ordinal();
        for (int offset = 1; offset < values.length; offset++) {
            Direction candidateDir = values[(startIndex + offset) % values.length];
            if (property.getPossibleValues().contains(candidateDir)) {
                BlockState candidate = state.setValue(property, candidateDir);
                if (candidate.canSurvive(level, pos)) {
                    return candidate;
                }
            }
        }
        return null;
    }

    private static void applyTransform(ServerLevel level, BlockPos pos, BlockState oldState, TransformResult result) {
        BlockPos chestPartnerPos = null;
        if (oldState.getBlock() instanceof ChestBlock && oldState.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
            chestPartnerPos = ChestBlock.getConnectedBlockPos(pos, oldState);
        }

        level.setBlock(pos, result.nextState(), result.updateFlags());

        if (chestPartnerPos != null) {
            BlockState partnerState = level.getBlockState(chestPartnerPos);
            if (partnerState.is(oldState.getBlock())
                    && partnerState.getValue(ChestBlock.TYPE) != ChestType.SINGLE
                    && ChestBlock.getConnectedBlockPos(chestPartnerPos, partnerState).equals(pos)) {
                level.setBlock(
                        chestPartnerPos,
                        partnerState.setValue(ChestBlock.TYPE, ChestType.SINGLE),
                        Block.UPDATE_CLIENTS
                );
            }
        }
    }

    @Override
    public void appendHoverText(
            ItemStack stack,
            TooltipContext context,
            TooltipDisplay tooltipDisplay,
            Consumer<Component> tooltipAdder,
            TooltipFlag flag
    ) {
        WrenchMode mode = getMode(stack);
        tooltipAdder.accept(
                Component.translatable(
                        "tooltip.tecton.mode",
                        Component.translatable(mode.translationKey()).withStyle(ChatFormatting.AQUA)
                ).withStyle(ChatFormatting.GRAY)
        );
        tooltipAdder.accept(Component.translatable("item.tecton.wrench.desc").withStyle(ChatFormatting.GRAY));
    }

    private record TransformResult(BlockState nextState, int updateFlags) {
    }
}
