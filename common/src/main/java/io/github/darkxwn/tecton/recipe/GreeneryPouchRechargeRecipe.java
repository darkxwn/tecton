package io.github.darkxwn.tecton.recipe;

import com.mojang.serialization.MapCodec;
import io.github.darkxwn.tecton.item.GreeneryPouchItem;
import io.github.darkxwn.tecton.registry.ModRecipeSerializers;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * Recharges a depleted {@link GreeneryPouchItem} with bone meal (+16) or seeds (+8) while preserving
 * all enchantments and stored mode/radius state.
 */
public class GreeneryPouchRechargeRecipe extends CustomRecipe {
    public static final int BONE_MEAL_CHARGE = 16;
    public static final int SEED_CHARGE = 8;

    public static final GreeneryPouchRechargeRecipe INSTANCE = new GreeneryPouchRechargeRecipe();
    public static final MapCodec<GreeneryPouchRechargeRecipe> MAP_CODEC = MapCodec.unit(INSTANCE);
    public static final StreamCodec<RegistryFriendlyByteBuf, GreeneryPouchRechargeRecipe> STREAM_CODEC =
            StreamCodec.unit(INSTANCE);
    public static final RecipeSerializer<GreeneryPouchRechargeRecipe> SERIALIZER =
            new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

    private GreeneryPouchRechargeRecipe() {
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return computeResult(input) != null;
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        ItemStack result = computeResult(input);
        return result != null ? result : ItemStack.EMPTY;
    }

    private static ItemStack computeResult(CraftingInput input) {
        ItemStack pouch = ItemStack.EMPTY;
        int totalCharge = 0;
        int lastChargeAdded = 0;
        int fuelCount = 0;

        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.getItem() instanceof GreeneryPouchItem) {
                if (!pouch.isEmpty() || stack.getCount() != 1) {
                    return null;
                }
                pouch = stack;
                continue;
            }

            int chargeValue = chargeValueOf(stack);
            if (chargeValue <= 0) {
                return null;
            }
            totalCharge += chargeValue;
            lastChargeAdded = chargeValue;
            fuelCount++;
        }

        if (pouch.isEmpty() || fuelCount == 0) {
            return null;
        }
        int missingCharges = GreeneryPouchItem.MAX_CHARGES - GreeneryPouchItem.getRemainingCharges(pouch);
        if (missingCharges <= 0) {
            return null;
        }
        // Prevent wasting extra fuel items once the pouch is already full.
        if (fuelCount > 1 && totalCharge - lastChargeAdded >= missingCharges) {
            return null;
        }

        ItemStack result = pouch.copyWithCount(1);
        GreeneryPouchItem.addCharges(result, totalCharge);
        return result;
    }

    public static int chargeValueOf(ItemStack stack) {
        if (stack.is(Items.BONE_MEAL)) {
            return BONE_MEAL_CHARGE;
        }
        if (stack.is(ItemTags.CHICKEN_FOOD)) {
            return SEED_CHARGE;
        }
        return 0;
    }

    @Override
    public RecipeSerializer<GreeneryPouchRechargeRecipe> getSerializer() {
        return ModRecipeSerializers.GREENERY_POUCH_RECHARGE.get();
    }
}
