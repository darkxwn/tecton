package io.github.darkxwn.tecton.compat.jei;

import io.github.darkxwn.tecton.Constants;
import io.github.darkxwn.tecton.registry.ModItems;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/**
 * Optional JEI integration registering descriptive info pages for Tecton tools.
 */
@JeiPlugin
public class TectonJeiPlugin implements IModPlugin {
    private static final Identifier PLUGIN_UID = Constants.id("jei_plugin");

    @Override
    public Identifier getPluginUid() {
        return PLUGIN_UID;
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addIngredientInfo(
                ModItems.trowels().stream().map(item -> new ItemStack(item.get())).toList(),
                VanillaTypes.ITEM_STACK,
                Component.translatable("jei.tecton.trowel.info")
        );
        registration.addIngredientInfo(
                ModItems.spatulas().stream().map(item -> new ItemStack(item.get())).toList(),
                VanillaTypes.ITEM_STACK,
                Component.translatable("jei.tecton.spatula.info")
        );
        registration.addIngredientInfo(
                ModItems.TAPE_MEASURE.get(),
                Component.translatable("jei.tecton.tape_measure.info")
        );
        registration.addIngredientInfo(
                ModItems.MAGNET.get(),
                Component.translatable("jei.tecton.magnet.info")
        );
        registration.addIngredientInfo(
                ModItems.HARD_HAT.get(),
                Component.translatable("jei.tecton.hard_hat.info")
        );
        registration.addIngredientInfo(
                ModItems.WRENCH.get(),
                Component.translatable("jei.tecton.wrench.info")
        );
        registration.addIngredientInfo(
                ModItems.DRAFTING_COMPASS.get(),
                Component.translatable("jei.tecton.drafting_compass.info")
        );
        registration.addIngredientInfo(
                ModItems.GREENERY_POUCH.get(),
                Component.translatable("jei.tecton.greenery_pouch.info")
        );
    }
}
