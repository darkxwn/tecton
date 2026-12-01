package io.github.darkxwn.tecton.platform.services;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Abstraction over optional accessory slot mods (e.g. Trinkets Updated on Fabric).
 */
public interface IAccessoryHelper {
    /** Returns whether an accessory slot provider mod is loaded at runtime. */
    boolean isAvailable();

    /** Finds the first equipped accessory stack matching {@code predicate}, or empty if unavailable. */
    Optional<ItemStack> findFirstEquipped(Player player, Predicate<ItemStack> predicate);

    /** Returns all equipped accessory stacks for {@code player}, or an empty list if unavailable. */
    List<ItemStack> getAllEquipped(Player player);
}
