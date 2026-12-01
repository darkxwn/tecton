package io.github.darkxwn.tecton.item;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Survival building trowel that places a random block from the player's hotbar (slots 0-8).
 */
public class TrowelItem extends Item {
    private final ToolMaterial material;

    public TrowelItem(ToolMaterial material, int durability, Properties properties) {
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
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }

        Level level = context.getLevel();
        if (!player.mayBuild() || !level.mayInteract(player, context.getClickedPos())) {
            return InteractionResult.FAIL;
        }

        BlockHitResult hitResult = toHitResult(context);
        List<ItemStack> placeable = collectPlaceableHotbarStacks(context, player, hitResult);
        if (placeable.isEmpty()) {
            return InteractionResult.PASS;
        }

        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        ItemStack chosen = placeable.get(level.getRandom().nextInt(placeable.size()));
        BlockItem blockItem = (BlockItem) chosen.getItem();
        BlockPlaceContext placeContext = new BlockPlaceContext(player, context.getHand(), chosen, hitResult);
        InteractionResult result = blockItem.place(placeContext);
        if (result.consumesAction()) {
            player.getInventory().setChanged();
            if (!player.hasInfiniteMaterials()) {
                context.getItemInHand().hurtAndBreak(1, player, context.getHand());
            }
        }
        return result;
    }

    private static BlockHitResult toHitResult(UseOnContext context) {
        return new BlockHitResult(
                context.getClickLocation(),
                context.getClickedFace(),
                context.getClickedPos(),
                context.isInside()
        );
    }

    private static List<ItemStack> collectPlaceableHotbarStacks(
            UseOnContext context,
            Player player,
            BlockHitResult hitResult
    ) {
        Inventory inventory = player.getInventory();
        int hotbarSize = Inventory.getSelectionSize();
        List<ItemStack> candidates = new ArrayList<>();

        for (int slot = 0; slot < hotbarSize; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.isEmpty() || !(stack.getItem() instanceof BlockItem blockItem)) {
                continue;
            }
            BlockPlaceContext checkContext = new BlockPlaceContext(
                    player,
                    context.getHand(),
                    stack,
                    hitResult
            );
            if (checkContext.canPlace()) {
                BlockState state = blockItem.getBlock().getStateForPlacement(checkContext);
                if (state != null) {
                    candidates.add(stack);
                }
            }
        }
        return candidates;
    }

    @Override
    public void appendHoverText(
            ItemStack stack,
            TooltipContext context,
            TooltipDisplay tooltipDisplay,
            Consumer<Component> tooltipAdder,
            TooltipFlag flag
    ) {
        tooltipAdder.accept(Component.translatable("item.tecton.trowel.desc").withStyle(ChatFormatting.GRAY));
    }
}
