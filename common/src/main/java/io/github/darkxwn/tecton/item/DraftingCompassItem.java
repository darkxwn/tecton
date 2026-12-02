package io.github.darkxwn.tecton.item;

import io.github.darkxwn.tecton.item.component.DraftingCompassData;
import io.github.darkxwn.tecton.registry.ModDataComponents;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * Building drafting compass that marks a circle centered on a clicked block (starting at radius 3,
 * minimum 1), adjusted with Shift + Mouse Wheel, and cleared on disconnect.
 */
public class DraftingCompassItem extends Item {
    public DraftingCompassItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    public static DraftingCompassData getData(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.DRAFTING_COMPASS_DATA.get(), DraftingCompassData.DEFAULT);
    }

    public static ItemStack findHeldCompass(Player player) {
        ItemStack main = player.getMainHandItem();
        if (main.getItem() instanceof DraftingCompassItem) {
            return main;
        }
        ItemStack offhand = player.getOffhandItem();
        if (offhand.getItem() instanceof DraftingCompassItem) {
            return offhand;
        }
        return ItemStack.EMPTY;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }

        Level level = context.getLevel();
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        BlockPos centerPos = context.getClickedPos();
        ItemStack stack = context.getItemInHand();
        DraftingCompassData updated = getData(stack).withCenter(GlobalPos.of(level.dimension(), centerPos));
        stack.set(ModDataComponents.DRAFTING_COMPASS_DATA.get(), updated);

        playClick(level, player, 1.15F);
        player.sendOverlayMessage(
                Component.translatable(
                        "message.tecton.drafting_compass.center_set",
                        centerPos.getX(),
                        centerPos.getY(),
                        centerPos.getZ(),
                        updated.radius(),
                        updated.radius() * 2 + 1
                ).withStyle(ChatFormatting.AQUA)
        );
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        DraftingCompassData data = getData(stack);
        if (data.center().isEmpty()) {
            return InteractionResult.PASS;
        }

        if (!level.isClientSide()) {
            stack.set(ModDataComponents.DRAFTING_COMPASS_DATA.get(), data.clearCenter());
            playClick(level, player, 0.7F);
            player.sendOverlayMessage(
                    Component.translatable("message.tecton.drafting_compass.cleared").withStyle(ChatFormatting.GRAY)
            );
        }
        return InteractionResult.SUCCESS;
    }

    public static void adjustRadius(Player player, int delta) {
        if (delta == 0) {
            return;
        }
        ItemStack stack = findHeldCompass(player);
        if (stack.isEmpty()) {
            return;
        }

        DraftingCompassData data = getData(stack);
        if (data.center().isEmpty()) {
            return;
        }

        int step = Integer.signum(delta);
        int nextRadius = DraftingCompassData.clampRadius(data.radius() + step);
        if (nextRadius != data.radius()) {
            stack.set(ModDataComponents.DRAFTING_COMPASS_DATA.get(), data.withRadius(nextRadius));
            playClick(player.level(), player, step > 0 ? 1.3F : 0.95F);
        }

        player.sendOverlayMessage(
                Component.translatable(
                        "message.tecton.drafting_compass.radius",
                        nextRadius,
                        nextRadius * 2 + 1
                ).withStyle(ChatFormatting.AQUA)
        );
    }

    public static void clearAllInInventory(Player player) {
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            clearIfNeeded(inventory.getItem(i));
        }
        if (player.containerMenu != null) {
            clearIfNeeded(player.containerMenu.getCarried());
        }
    }

    private static void clearIfNeeded(ItemStack stack) {
        if (!(stack.getItem() instanceof DraftingCompassItem)) {
            return;
        }
        if (getData(stack).center().isPresent()) {
            stack.set(ModDataComponents.DRAFTING_COMPASS_DATA.get(), DraftingCompassData.DEFAULT);
        }
    }

    private static void playClick(Level level, Player player, float pitch) {
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.COMPARATOR_CLICK, SoundSource.PLAYERS, 0.5F, pitch);
    }

    @Override
    public void appendHoverText(
            ItemStack stack,
            TooltipContext context,
            TooltipDisplay tooltipDisplay,
            Consumer<Component> tooltipAdder,
            TooltipFlag flag
    ) {
        DraftingCompassData data = getData(stack);
        if (data.center().isPresent()) {
            tooltipAdder.accept(
                    Component.translatable(
                            "tooltip.tecton.drafting_compass.radius",
                            Component.literal(String.valueOf(data.radius())).withStyle(ChatFormatting.AQUA)
                    ).withStyle(ChatFormatting.GRAY)
            );
        }
        tooltipAdder.accept(Component.translatable("item.tecton.drafting_compass.desc").withStyle(ChatFormatting.GRAY));
    }
}
