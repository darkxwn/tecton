package io.github.darkxwn.tecton.item;

import io.github.darkxwn.tecton.platform.Services;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * Survival block-swapping spatula: replaces the clicked block with the block held in the offhand,
 * dropping the original block intact (built-in silk-touch drop behavior).
 */
public class SpatulaItem extends Item {
    private static final int SWAP_COOLDOWN_TICKS = 3;

    private final ToolMaterial material;

    public SpatulaItem(ToolMaterial material, int durability, Properties properties) {
        super(applyToolProperties(material, durability, properties));
        this.material = material;
    }

    private static Properties applyToolProperties(ToolMaterial material, int durability, Properties properties) {
        Properties configured = properties
                .durability(durability)
                .repairable(material.repairItems())
                .enchantable(material.enchantmentValue());
        if (material == ToolMaterial.NETHERITE) {
            configured = configured.fireResistant();
        }
        return configured;
    }

    public ToolMaterial getMaterial() {
        return material;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getHand() != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }

        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }

        ItemStack offhand = player.getOffhandItem();
        if (offhand.isEmpty() || !(offhand.getItem() instanceof BlockItem replacementItem)) {
            return InteractionResult.PASS;
        }

        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState oldState = level.getBlockState(pos);

        if (!isSwappableTarget(level, pos, oldState, replacementItem.getBlock())) {
            return InteractionResult.PASS;
        }

        if (!player.mayBuild() || !level.mayInteract(player, pos)) {
            return InteractionResult.FAIL;
        }

        if (oldState.requiresCorrectToolForDrops() && oldState.is(material.incorrectBlocksForDrops())) {
            if (!level.isClientSide()) {
                player.sendOverlayMessage(
                        Component.translatable("message.tecton.spatula.tier_too_low").withStyle(ChatFormatting.RED)
                );
            }
            return InteractionResult.FAIL;
        }

        BlockPlaceContext placeContext = createInPlaceContext(level, player, offhand, context, pos);
        BlockState targetState = replacementItem.getBlock().getStateForPlacement(placeContext);
        if (targetState == null) {
            return InteractionResult.FAIL;
        }

        targetState = copyCompatibleProperties(oldState, targetState);
        if (!targetState.canSurvive(level, pos)
                || !level.isUnobstructed(targetState, pos, CollisionContext.of(player))) {
            return InteractionResult.FAIL;
        }

        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        if (!(level instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.PASS;
        }

        BlockEntity oldBlockEntity = serverLevel.getBlockEntity(pos);
        if (oldBlockEntity instanceof Container container && !container.isEmpty()) {
            serverPlayer.sendOverlayMessage(
                    Component.translatable("message.tecton.spatula.container_not_empty").withStyle(ChatFormatting.RED)
            );
            return InteractionResult.FAIL;
        }

        if (!Services.PLATFORM.canBreakBlock(serverLevel, serverPlayer, pos, oldState, oldBlockEntity)) {
            return InteractionResult.FAIL;
        }

        ItemStack virtualTool = createSilkTouchTool(serverLevel, material, oldState);
        List<ItemStack> drops = Block.getDrops(oldState, serverLevel, pos, oldBlockEntity, serverPlayer, virtualTool);

        int updateFlags = oldState.hasProperty(BlockStateProperties.STAIRS_SHAPE)
                && targetState.hasProperty(BlockStateProperties.STAIRS_SHAPE)
                ? Block.UPDATE_NEIGHBORS | Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE
                : Block.UPDATE_ALL;
        serverLevel.setBlock(pos, targetState, updateFlags);
        replacementItem.getBlock().setPlacedBy(serverLevel, pos, targetState, serverPlayer, offhand);

        if (!serverPlayer.hasInfiniteMaterials()) {
            for (ItemStack drop : drops) {
                if (!drop.isEmpty()) {
                    Block.popResourceFromFace(serverLevel, pos, context.getClickedFace(), drop);
                }
            }
            offhand.consume(1, serverPlayer);
            context.getItemInHand().hurtAndBreak(1, serverPlayer, InteractionHand.MAIN_HAND);
        }

        serverLevel.levelEvent(null, 2001, pos, Block.getId(oldState));
        SoundType placeSound = targetState.getSoundType();
        serverLevel.playSound(
                null,
                pos,
                placeSound.getPlaceSound(),
                SoundSource.BLOCKS,
                (placeSound.getVolume() + 1.0F) / 2.0F,
                placeSound.getPitch() * 0.8F
        );
        serverPlayer.getCooldowns().addCooldown(context.getItemInHand(), SWAP_COOLDOWN_TICKS);
        return InteractionResult.SUCCESS;
    }

    public static boolean shouldInterceptBlockUse(Level level, Player player, BlockPos pos, BlockState state) {
        ItemStack offhand = player.getOffhandItem();
        if (offhand.isEmpty() || !(offhand.getItem() instanceof BlockItem replacementItem)) {
            return false;
        }
        return isSwappableTarget(level, pos, state, replacementItem.getBlock());
    }

    private static boolean isSwappableTarget(Level level, BlockPos pos, BlockState state, Block replacementBlock) {
        if (state.isAir() || state.getBlock() instanceof LiquidBlock || state.getDestroySpeed(level, pos) < 0.0F) {
            return false;
        }
        if (state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)
                || state.getBlock() instanceof BedBlock) {
            return false;
        }
        if (state.hasBlockEntity()) {
            if (state.hasProperty(BlockStateProperties.CHEST_TYPE)
                    && state.getValue(BlockStateProperties.CHEST_TYPE) != ChestType.SINGLE) {
                return false;
            }
            if (!(level.getBlockEntity(pos) instanceof Container)) {
                return false;
            }
        }
        return state.getBlock() != replacementBlock;
    }

    private static BlockPlaceContext createInPlaceContext(
            Level level,
            Player player,
            ItemStack stack,
            UseOnContext sourceContext,
            BlockPos targetPos
    ) {
        BlockHitResult targetHit = new BlockHitResult(
                sourceContext.getClickLocation(),
                sourceContext.getClickedFace(),
                targetPos,
                sourceContext.isInside()
        );
        return new BlockPlaceContext(level, player, InteractionHand.OFF_HAND, stack, targetHit) {
            @Override
            public BlockPos getClickedPos() {
                return targetPos;
            }

            @Override
            public boolean canPlace() {
                return true;
            }
        };
    }

    private static BlockState copyCompatibleProperties(BlockState source, BlockState target) {
        BlockState updated = copyIfPresent(source, target, BlockStateProperties.FACING);
        updated = copyIfPresent(source, updated, BlockStateProperties.HORIZONTAL_FACING);
        updated = copyIfPresent(source, updated, BlockStateProperties.FACING_HOPPER);
        updated = copyHorizontalFacingCross(source, updated);
        updated = copyIfPresent(source, updated, BlockStateProperties.AXIS);
        updated = copyIfPresent(source, updated, BlockStateProperties.HORIZONTAL_AXIS);
        updated = copyIfPresent(source, updated, BlockStateProperties.HALF);
        updated = copyIfPresent(source, updated, BlockStateProperties.STAIRS_SHAPE);
        updated = copySlabAndHalf(source, updated);

        if (!isDoubleSlab(updated)) {
            updated = copyIfPresent(source, updated, BlockStateProperties.WATERLOGGED);
        }
        return updated;
    }

    private static BlockState copyHorizontalFacingCross(BlockState source, BlockState target) {
        if (source.hasProperty(BlockStateProperties.FACING)
                && target.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            Direction direction = source.getValue(BlockStateProperties.FACING);
            if (direction.getAxis().isHorizontal()) {
                return target.setValue(BlockStateProperties.HORIZONTAL_FACING, direction);
            }
        }
        if (source.hasProperty(BlockStateProperties.HORIZONTAL_FACING)
                && target.hasProperty(BlockStateProperties.FACING)) {
            Direction direction = source.getValue(BlockStateProperties.HORIZONTAL_FACING);
            if (BlockStateProperties.FACING.getPossibleValues().contains(direction)) {
                return target.setValue(BlockStateProperties.FACING, direction);
            }
        }
        return target;
    }

    private static BlockState copySlabAndHalf(BlockState source, BlockState target) {
        if (source.hasProperty(BlockStateProperties.SLAB_TYPE)
                && target.hasProperty(BlockStateProperties.SLAB_TYPE)) {
            SlabType oldSlab = source.getValue(BlockStateProperties.SLAB_TYPE);
            SlabType newSlab = target.getValue(BlockStateProperties.SLAB_TYPE);
            if (oldSlab != SlabType.DOUBLE && newSlab != SlabType.DOUBLE) {
                return target.setValue(BlockStateProperties.SLAB_TYPE, oldSlab);
            }
            return target;
        }
        if (source.hasProperty(BlockStateProperties.SLAB_TYPE)
                && target.hasProperty(BlockStateProperties.HALF)) {
            SlabType oldSlab = source.getValue(BlockStateProperties.SLAB_TYPE);
            if (oldSlab == SlabType.TOP || oldSlab == SlabType.BOTTOM) {
                return target.setValue(BlockStateProperties.HALF, oldSlab == SlabType.TOP ? Half.TOP : Half.BOTTOM);
            }
        }
        if (source.hasProperty(BlockStateProperties.HALF)
                && target.hasProperty(BlockStateProperties.SLAB_TYPE)
                && target.getValue(BlockStateProperties.SLAB_TYPE) != SlabType.DOUBLE) {
            Half oldHalf = source.getValue(BlockStateProperties.HALF);
            return target.setValue(BlockStateProperties.SLAB_TYPE, oldHalf == Half.TOP ? SlabType.TOP : SlabType.BOTTOM);
        }
        return target;
    }

    private static boolean isDoubleSlab(BlockState state) {
        return state.hasProperty(BlockStateProperties.SLAB_TYPE)
                && state.getValue(BlockStateProperties.SLAB_TYPE) == SlabType.DOUBLE;
    }

    private static <T extends Comparable<T>> BlockState copyIfPresent(
            BlockState source,
            BlockState target,
            Property<T> property
    ) {
        if (!source.hasProperty(property) || !target.hasProperty(property)) {
            return target;
        }
        T value = source.getValue(property);
        return property.getPossibleValues().contains(value) ? target.setValue(property, value) : target;
    }

    private static ItemStack createSilkTouchTool(ServerLevel level, ToolMaterial material, BlockState state) {
        Item baseTool = selectMatchingToolItem(material, state);
        ItemStack virtualTool = new ItemStack(baseTool);
        level.registryAccess()
                .lookupOrThrow(Registries.ENCHANTMENT)
                .get(Enchantments.SILK_TOUCH)
                .ifPresent(silkTouch -> virtualTool.enchant(silkTouch, 1));
        return virtualTool;
    }

    private static Item selectMatchingToolItem(ToolMaterial material, BlockState state) {
        if (state.is(BlockTags.MINEABLE_WITH_SHOVEL)) {
            return shovelFor(material);
        }
        if (state.is(BlockTags.MINEABLE_WITH_AXE)) {
            return axeFor(material);
        }
        if (state.is(BlockTags.MINEABLE_WITH_HOE)) {
            return hoeFor(material);
        }
        if (state.is(BlockTags.SWORD_EFFICIENT)) {
            return swordFor(material);
        }
        return pickaxeFor(material);
    }

    private static Item pickaxeFor(ToolMaterial material) {
        if (material == ToolMaterial.COPPER) return Items.COPPER_PICKAXE;
        if (material == ToolMaterial.IRON) return Items.IRON_PICKAXE;
        if (material == ToolMaterial.GOLD) return Items.GOLDEN_PICKAXE;
        if (material == ToolMaterial.DIAMOND) return Items.DIAMOND_PICKAXE;
        return Items.NETHERITE_PICKAXE;
    }

    private static Item shovelFor(ToolMaterial material) {
        if (material == ToolMaterial.COPPER) return Items.COPPER_SHOVEL;
        if (material == ToolMaterial.IRON) return Items.IRON_SHOVEL;
        if (material == ToolMaterial.GOLD) return Items.GOLDEN_SHOVEL;
        if (material == ToolMaterial.DIAMOND) return Items.DIAMOND_SHOVEL;
        return Items.NETHERITE_SHOVEL;
    }

    private static Item axeFor(ToolMaterial material) {
        if (material == ToolMaterial.COPPER) return Items.COPPER_AXE;
        if (material == ToolMaterial.IRON) return Items.IRON_AXE;
        if (material == ToolMaterial.GOLD) return Items.GOLDEN_AXE;
        if (material == ToolMaterial.DIAMOND) return Items.DIAMOND_AXE;
        return Items.NETHERITE_AXE;
    }

    private static Item hoeFor(ToolMaterial material) {
        if (material == ToolMaterial.COPPER) return Items.COPPER_HOE;
        if (material == ToolMaterial.IRON) return Items.IRON_HOE;
        if (material == ToolMaterial.GOLD) return Items.GOLDEN_HOE;
        if (material == ToolMaterial.DIAMOND) return Items.DIAMOND_HOE;
        return Items.NETHERITE_HOE;
    }

    private static Item swordFor(ToolMaterial material) {
        if (material == ToolMaterial.COPPER) return Items.COPPER_SWORD;
        if (material == ToolMaterial.IRON) return Items.IRON_SWORD;
        if (material == ToolMaterial.GOLD) return Items.GOLDEN_SWORD;
        if (material == ToolMaterial.DIAMOND) return Items.DIAMOND_SWORD;
        return Items.NETHERITE_SWORD;
    }

    @Override
    public void appendHoverText(
            ItemStack stack,
            TooltipContext context,
            TooltipDisplay tooltipDisplay,
            Consumer<Component> tooltipAdder,
            TooltipFlag flag
    ) {
        tooltipAdder.accept(Component.translatable("item.tecton.spatula.desc").withStyle(ChatFormatting.GRAY));
    }
}
