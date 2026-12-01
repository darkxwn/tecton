package io.github.darkxwn.tecton.compat.trinkets;

import eu.pb4.trinkets.api.TrinketAttachment;
import eu.pb4.trinkets.api.TrinketSlotAccess;
import eu.pb4.trinkets.api.TrinketsApi;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Isolated integration with Trinkets Updated. Must only be loaded when the {@code trinkets} mod is present.
 */
public final class TrinketsCompat {
    private TrinketsCompat() {
    }

    public static Optional<ItemStack> findFirstEquipped(Player player, Predicate<ItemStack> predicate) {
        TrinketAttachment attachment = TrinketsApi.getAttachment(player);
        if (attachment == null) {
            return Optional.empty();
        }
        return attachment.findFirst(predicate).map(TrinketSlotAccess::get);
    }

    public static List<ItemStack> getAllEquipped(Player player) {
        TrinketAttachment attachment = TrinketsApi.getAttachment(player);
        if (attachment == null) {
            return List.of();
        }
        return attachment.allEquipped(false).stream()
                .map(TrinketSlotAccess::get)
                .filter(stack -> !stack.isEmpty())
                .toList();
    }
}
