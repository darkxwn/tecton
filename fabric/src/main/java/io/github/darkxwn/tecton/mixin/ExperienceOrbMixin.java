package io.github.darkxwn.tecton.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.darkxwn.tecton.item.GreeneryPouchItem;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantedItemInUse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Prevents experience orbs (e.g. Mending) from refilling Greenery Pouch charges or consuming XP on it.
 */
@Mixin(ExperienceOrb.class)
public abstract class ExperienceOrbMixin {
    @WrapOperation(
            method = "repairPlayerItems",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getRandomItemWith(Lnet/minecraft/core/component/DataComponentType;Lnet/minecraft/world/entity/LivingEntity;Ljava/util/function/Predicate;)Ljava/util/Optional;"
            )
    )
    private Optional<EnchantedItemInUse> tecton$excludeGreeneryPouchFromXpRepair(
            DataComponentType<?> componentType,
            LivingEntity entity,
            Predicate<ItemStack> predicate,
            Operation<Optional<EnchantedItemInUse>> original
    ) {
        return original.call(
                componentType,
                entity,
                (Predicate<ItemStack>) stack -> !(stack.getItem() instanceof GreeneryPouchItem) && predicate.test(stack)
        );
    }
}
