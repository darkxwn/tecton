package io.github.darkxwn.tecton.registry;

import io.github.darkxwn.tecton.platform.Services;
import io.github.darkxwn.tecton.recipe.GreeneryPouchRechargeRecipe;
import java.util.function.Supplier;
import net.minecraft.world.item.crafting.RecipeSerializer;

public final class ModRecipeSerializers {
    public static final Supplier<RecipeSerializer<GreeneryPouchRechargeRecipe>> GREENERY_POUCH_RECHARGE =
            Services.PLATFORM.registerRecipeSerializer(
                    "greenery_pouch_recharge",
                    GreeneryPouchRechargeRecipe.SERIALIZER
            );

    private ModRecipeSerializers() {
    }

    public static void init() {
        // Ensures static recipe serializer registration executes during mod initialization.
    }
}
