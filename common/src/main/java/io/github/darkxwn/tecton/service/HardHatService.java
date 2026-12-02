package io.github.darkxwn.tecton.service;

import io.github.darkxwn.tecton.Constants;
import io.github.darkxwn.tecton.item.HardHatItem;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Handles Trinkets {@code head/hat} reach bonuses and falling anvil/stalactite protection
 * for {@link HardHatItem}.
 */
public final class HardHatService {
    public static final Identifier TRINKET_REACH_MODIFIER_ID = Constants.id("hard_hat_trinket_reach");
    private static final AttributeModifier TRINKET_REACH_MODIFIER = new AttributeModifier(
            TRINKET_REACH_MODIFIER_ID,
            HardHatItem.BLOCK_REACH_BONUS,
            AttributeModifier.Operation.ADD_VALUE
    );

    private HardHatService() {
    }

    public static void tickServer(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            syncAccessoryReachBonus(player);
        }
    }

    private static void syncAccessoryReachBonus(ServerPlayer player) {
        AttributeInstance reachAttribute = player.getAttribute(Attributes.BLOCK_INTERACTION_RANGE);
        if (reachAttribute == null) {
            return;
        }

        // Only grant the Trinkets reach modifier when the head slot is not already providing it.
        boolean shouldHaveTrinketBonus = HardHatItem.isWearingInAccessorySlot(player)
                && !HardHatItem.isWearingInHeadSlot(player);
        boolean hasTrinketBonus = reachAttribute.hasModifier(TRINKET_REACH_MODIFIER_ID);

        if (shouldHaveTrinketBonus && !hasTrinketBonus) {
            reachAttribute.addTransientModifier(TRINKET_REACH_MODIFIER);
        } else if (!shouldHaveTrinketBonus && hasTrinketBonus) {
            reachAttribute.removeModifier(TRINKET_REACH_MODIFIER_ID);
        }
    }

    public static boolean shouldNegateDamage(LivingEntity entity, DamageSource source) {
        if (!entity.isAlive()) {
            return false;
        }
        boolean isOverheadImpact = source.is(DamageTypes.FALLING_ANVIL)
                || source.is(DamageTypes.FALLING_STALACTITE)
                || source.is(DamageTypeTags.DAMAGES_HELMET);
        return isOverheadImpact && HardHatItem.isWearing(entity);
    }
}
