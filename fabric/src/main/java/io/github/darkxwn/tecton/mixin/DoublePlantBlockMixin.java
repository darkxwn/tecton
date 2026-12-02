package io.github.darkxwn.tecton.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.darkxwn.tecton.item.GreeneryPouchItem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Suppresses double-plant drops when broken left-click with a {@link GreeneryPouchItem}.
 */
@Mixin(DoublePlantBlock.class)
public abstract class DoublePlantBlockMixin {
    @WrapOperation(
            method = "playerWillDestroy",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/player/Player;preventsBlockDrops()Z"
            )
    )
    private boolean tecton$suppressPouchDoublePlantDrops(
            Player instance,
            Operation<Boolean> original,
            @Local(argsOnly = true) BlockState state
    ) {
        return original.call(instance) || GreeneryPouchItem.shouldSuppressPlantDrops(instance, state);
    }
}
