package io.github.darkxwn.tecton.platform;

import io.github.darkxwn.tecton.compat.trinkets.TrinketsCompat;
import io.github.darkxwn.tecton.platform.services.IAccessoryHelper;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Fabric implementation of {@link IAccessoryHelper} with optional Trinkets Updated support.
 */
public class FabricAccessoryHelper implements IAccessoryHelper {
    private static final String TRINKETS_MOD_ID = "trinkets";

    @Override
    public boolean isAvailable() {
        return FabricLoader.getInstance().isModLoaded(TRINKETS_MOD_ID);
    }

    @Override
    public Optional<ItemStack> findFirstEquipped(Player player, Predicate<ItemStack> predicate) {
        if (!isAvailable()) {
            return Optional.empty();
        }
        return TrinketsCompat.findFirstEquipped(player, predicate);
    }

    @Override
    public List<ItemStack> getAllEquipped(Player player) {
        if (!isAvailable()) {
            return List.of();
        }
        return TrinketsCompat.getAllEquipped(player);
    }
}
