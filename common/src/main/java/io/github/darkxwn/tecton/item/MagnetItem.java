package io.github.darkxwn.tecton.item;

import io.github.darkxwn.tecton.registry.ModDataComponents;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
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

/**
 * Survival item magnet toggled with Shift + Right-Click. Works from the inventory or a Trinkets belt slot.
 */
public class MagnetItem extends Item {
    public MagnetItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    public static boolean isEnabled(ItemStack stack) {
        return stack.getItem() instanceof MagnetItem
                && Boolean.TRUE.equals(stack.getOrDefault(ModDataComponents.MAGNET_ENABLED.get(), Boolean.FALSE));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        return handleToggle(level, player, player.getItemInHand(hand));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        return handleToggle(context.getLevel(), player, context.getItemInHand());
    }

    private static InteractionResult handleToggle(Level level, Player player, ItemStack stack) {
        if (!player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }

        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        boolean nextState = !isEnabled(stack);
        stack.set(ModDataComponents.MAGNET_ENABLED.get(), nextState);

        level.playSound(
                null,
                player.getX(),
                player.getY(),
                player.getZ(),
                nextState ? SoundEvents.EXPERIENCE_ORB_PICKUP : SoundEvents.COMPARATOR_CLICK,
                SoundSource.PLAYERS,
                0.45F,
                nextState ? 1.25F : 0.75F
        );

        player.sendOverlayMessage(
                Component.translatable(
                        "message.tecton.magnet.toggled",
                        Component.translatable(nextState ? "tooltip.tecton.magnet.state.on" : "tooltip.tecton.magnet.state.off")
                                .withStyle(nextState ? ChatFormatting.GREEN : ChatFormatting.RED)
                ).withStyle(ChatFormatting.GRAY)
        );
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return isEnabled(stack);
    }

    @Override
    public void appendHoverText(
            ItemStack stack,
            TooltipContext context,
            TooltipDisplay tooltipDisplay,
            Consumer<Component> tooltipAdder,
            TooltipFlag flag
    ) {
        boolean enabled = isEnabled(stack);
        tooltipAdder.accept(
                Component.translatable(
                        "tooltip.tecton.mode",
                        Component.translatable(enabled ? "tooltip.tecton.magnet.state.on" : "tooltip.tecton.magnet.state.off")
                                .withStyle(enabled ? ChatFormatting.GREEN : ChatFormatting.RED)
                ).withStyle(ChatFormatting.GRAY)
        );
        tooltipAdder.accept(Component.translatable("item.tecton.magnet.desc").withStyle(ChatFormatting.GRAY));
    }
}
