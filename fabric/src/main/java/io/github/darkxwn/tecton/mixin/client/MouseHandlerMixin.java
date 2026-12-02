package io.github.darkxwn.tecton.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.darkxwn.tecton.item.DraftingCompassItem;
import io.github.darkxwn.tecton.network.DraftingCompassScrollPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Intercepts Shift + Mouse Wheel while holding {@link DraftingCompassItem} with an active center
 * to adjust the circle radius instead of switching the hotbar slot.
 */
@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @WrapOperation(
            method = "onScroll",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/ScrollWheelHandler;getNextScrollWheelSelection(DII)I"
            )
    )
    private int tecton$handleDraftingCompassScroll(
            double wheel,
            int currentSelected,
            int limit,
            Operation<Integer> original
    ) {
        LocalPlayer player = this.minecraft.player;
        if (wheel != 0.0 && player != null && player.isShiftKeyDown()) {
            ItemStack compass = DraftingCompassItem.findHeldCompass(player);
            if (!compass.isEmpty() && DraftingCompassItem.getData(compass).center().isPresent()) {
                if (ClientPlayNetworking.canSend(DraftingCompassScrollPayload.TYPE)) {
                    ClientPlayNetworking.send(new DraftingCompassScrollPayload(wheel > 0.0 ? 1 : -1));
                }
                return currentSelected;
            }
        }
        return original.call(wheel, currentSelected, limit);
    }
}
