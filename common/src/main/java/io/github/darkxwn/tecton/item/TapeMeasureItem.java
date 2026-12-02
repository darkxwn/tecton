package io.github.darkxwn.tecton.item;

import io.github.darkxwn.tecton.item.component.TapeMeasureData;
import io.github.darkxwn.tecton.item.component.TapeMeasureData.MidpointResult;
import io.github.darkxwn.tecton.item.component.TapeMeasureData.Mode;
import io.github.darkxwn.tecton.registry.ModDataComponents;
import java.util.Locale;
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
 * Building tape measure with Distance and Midpoint modes, supporting 3D world gizmo highlights
 * and up to 128 blocks range.
 */
public class TapeMeasureItem extends Item {
    public static final int MAX_DISTANCE = 128;

    public TapeMeasureItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    public static TapeMeasureData getData(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.TAPE_MEASURE_DATA.get(), TapeMeasureData.DEFAULT);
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
            return toggleMode(level, player, stack);
        }

        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        TapeMeasureData data = getData(stack);
        BlockPos clickedPos = context.getClickedPos();
        GlobalPos clickedGlobal = GlobalPos.of(level.dimension(), clickedPos);

        boolean startsFresh = data.pointA().isEmpty()
                || data.pointB().isPresent()
                || !data.pointA().get().dimension().equals(level.dimension());

        if (startsFresh) {
            TapeMeasureData updated = data.startMeasurement(clickedGlobal);
            stack.set(ModDataComponents.TAPE_MEASURE_DATA.get(), updated);
            playClick(level, player, 1.15F);
            player.sendOverlayMessage(
                    Component.translatable(
                            "message.tecton.tape_measure.point_a",
                            clickedPos.getX(),
                            clickedPos.getY(),
                            clickedPos.getZ()
                    ).withStyle(ChatFormatting.YELLOW)
            );
            return InteractionResult.SUCCESS;
        }

        BlockPos posA = data.pointA().get().pos();
        double straightDistance = Math.sqrt(posA.distSqr(clickedPos));
        if (straightDistance > MAX_DISTANCE) {
            playClick(level, player, 0.55F);
            player.sendOverlayMessage(
                    Component.translatable("message.tecton.tape_measure.too_far", MAX_DISTANCE)
                            .withStyle(ChatFormatting.RED)
            );
            return InteractionResult.FAIL;
        }

        TapeMeasureData updated = data.withPointB(clickedGlobal);
        stack.set(ModDataComponents.TAPE_MEASURE_DATA.get(), updated);
        playClick(level, player, 1.35F);
        sendMeasurementOverlay(player, updated, posA, clickedPos);
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            return toggleMode(level, player, stack);
        }

        TapeMeasureData data = getData(stack);
        if (data.pointA().isEmpty() && data.pointB().isEmpty()) {
            return InteractionResult.PASS;
        }

        if (!level.isClientSide()) {
            stack.set(ModDataComponents.TAPE_MEASURE_DATA.get(), data.clearPoints());
            playClick(level, player, 0.7F);
            player.sendOverlayMessage(
                    Component.translatable("message.tecton.tape_measure.cleared").withStyle(ChatFormatting.GRAY)
            );
        }
        return InteractionResult.SUCCESS;
    }

    private static InteractionResult toggleMode(Level level, Player player, ItemStack stack) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        TapeMeasureData updated = getData(stack).toggleMode();
        stack.set(ModDataComponents.TAPE_MEASURE_DATA.get(), updated);
        playClick(level, player, updated.mode() == Mode.DISTANCE ? 1.1F : 0.9F);

        if (updated.pointA().isPresent()
                && updated.pointB().isPresent()
                && updated.pointA().get().dimension().equals(level.dimension())
                && updated.pointB().get().dimension().equals(level.dimension())) {
            sendMeasurementOverlay(player, updated, updated.pointA().get().pos(), updated.pointB().get().pos());
        } else {
            player.sendOverlayMessage(
                    Component.translatable(
                            "message.tecton.tape_measure.mode_changed",
                            Component.translatable(updated.mode().translationKey()).withStyle(ChatFormatting.AQUA)
                    ).withStyle(ChatFormatting.WHITE)
            );
        }
        return InteractionResult.SUCCESS;
    }

    private static void sendMeasurementOverlay(Player player, TapeMeasureData data, BlockPos a, BlockPos b) {
        if (data.mode() == Mode.DISTANCE) {
            int spanX = Math.abs(b.getX() - a.getX()) + 1;
            int spanY = Math.abs(b.getY() - a.getY()) + 1;
            int spanZ = Math.abs(b.getZ() - a.getZ()) + 1;
            double distance = Math.sqrt(a.distSqr(b));
            String formattedDistance = String.format(Locale.ROOT, "%.1f", distance);
            player.sendOverlayMessage(
                    Component.translatable(
                            "message.tecton.tape_measure.distance_result",
                            spanX,
                            spanY,
                            spanZ,
                            formattedDistance
                    ).withStyle(ChatFormatting.AQUA)
            );
            return;
        }

        MidpointResult midpoint = TapeMeasureData.computeMidpoint(a, b);
        if (midpoint.blocks().size() == 1) {
            BlockPos center = midpoint.blocks().getFirst();
            player.sendOverlayMessage(
                    Component.translatable(
                            "message.tecton.tape_measure.midpoint_single",
                            center.getX(),
                            center.getY(),
                            center.getZ()
                    ).withStyle(ChatFormatting.GREEN)
            );
        } else if (midpoint.blocks().size() == 2) {
            BlockPos first = midpoint.blocks().get(0);
            BlockPos second = midpoint.blocks().get(1);
            player.sendOverlayMessage(
                    Component.translatable(
                            "message.tecton.tape_measure.midpoint_double",
                            first.getX(), first.getY(), first.getZ(),
                            second.getX(), second.getY(), second.getZ()
                    ).withStyle(ChatFormatting.GREEN)
            );
        } else {
            BlockPos min = midpoint.min();
            BlockPos max = midpoint.max();
            player.sendOverlayMessage(
                    Component.translatable(
                            "message.tecton.tape_measure.midpoint_area",
                            min.getX(), min.getY(), min.getZ(),
                            max.getX(), max.getY(), max.getZ()
                    ).withStyle(ChatFormatting.GREEN)
            );
        }
    }

    public static void clearAllInInventory(Player player) {
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            clearPointsIfNeeded(inventory.getItem(i));
        }
        if (player.containerMenu != null) {
            clearPointsIfNeeded(player.containerMenu.getCarried());
        }
    }

    private static void clearPointsIfNeeded(ItemStack stack) {
        if (!(stack.getItem() instanceof TapeMeasureItem)) {
            return;
        }
        TapeMeasureData data = getData(stack);
        if (data.pointA().isPresent() || data.pointB().isPresent()) {
            stack.set(ModDataComponents.TAPE_MEASURE_DATA.get(), data.clearPoints());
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
        TapeMeasureData data = getData(stack);
        tooltipAdder.accept(
                Component.translatable(
                        "tooltip.tecton.mode",
                        Component.translatable(data.mode().translationKey()).withStyle(ChatFormatting.AQUA)
                ).withStyle(ChatFormatting.GRAY)
        );
        tooltipAdder.accept(Component.translatable("item.tecton.tape_measure.desc").withStyle(ChatFormatting.GRAY));
    }
}
