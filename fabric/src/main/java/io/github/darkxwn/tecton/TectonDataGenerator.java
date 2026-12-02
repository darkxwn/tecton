package io.github.darkxwn.tecton;

import io.github.darkxwn.tecton.registry.ModItems;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.DataGeneratorEntrypoint;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagsProvider;
import net.minecraft.advancements.Advancement;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.tags.BlockItemTagAppender;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.ItemLike;

public class TectonDataGenerator implements DataGeneratorEntrypoint {
    private static final TagKey<Item> TRINKETS_LEGS_BELT =
            TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("trinkets", "legs/belt"));
    private static final TagKey<Item> TRINKETS_HEAD_HAT =
            TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("trinkets", "head/hat"));

    @Override
    public void onInitializeDataGenerator(FabricDataGenerator fabricDataGenerator) {
        FabricDataGenerator.Pack pack = fabricDataGenerator.createPack();
        pack.addProvider(TectonItemTagProvider::new);
        pack.addProvider(TectonModelProvider::new);
        pack.addProvider(TectonRecipeProvider::new);
    }

    private static final class TectonItemTagProvider extends FabricTagsProvider.ItemTagsProvider {
        private TectonItemTagProvider(
                FabricPackOutput output,
                CompletableFuture<HolderLookup.Provider> registriesFuture
        ) {
            super(output, registriesFuture);
        }

        @Override
        protected void addTags(HolderLookup.Provider wrapperLookup) {
            BlockItemTagAppender<Item> durability = builder(ItemTags.DURABILITY_ENCHANTABLE);
            ModItems.trowels().forEach(item -> durability.add(keyOf(item.get())));
            ModItems.spatulas().forEach(item -> durability.add(keyOf(item.get())));

            builder(TRINKETS_LEGS_BELT).add(keyOf(ModItems.MAGNET.get()));
            builder(TRINKETS_HEAD_HAT).add(keyOf(ModItems.HARD_HAT.get()));
        }

        private static ResourceKey<Item> keyOf(Item item) {
            return BuiltInRegistries.ITEM.getResourceKey(item).orElseThrow();
        }
    }

    private static final class TectonModelProvider extends FabricModelProvider {
        private TectonModelProvider(FabricPackOutput output) {
            super(output);
        }

        @Override
        public void generateBlockStateModels(BlockModelGenerators blockStateModelGenerator) {
            // No custom blocks in Tecton yet.
        }

        @Override
        public void generateItemModels(ItemModelGenerators itemModelGenerator) {
            ModItems.trowels().forEach(item ->
                    itemModelGenerator.generateFlatItem(item.get(), ModelTemplates.FLAT_HANDHELD_ITEM));
            ModItems.spatulas().forEach(item ->
                    itemModelGenerator.generateFlatItem(item.get(), ModelTemplates.FLAT_HANDHELD_ITEM));
            itemModelGenerator.generateFlatItem(ModItems.TAPE_MEASURE.get(), ModelTemplates.FLAT_ITEM);
            itemModelGenerator.generateFlatItem(ModItems.MAGNET.get(), ModelTemplates.FLAT_ITEM);
            itemModelGenerator.generateFlatItem(ModItems.HARD_HAT.get(), ModelTemplates.FLAT_ITEM);
            itemModelGenerator.generateFlatItem(ModItems.WRENCH.get(), ModelTemplates.FLAT_HANDHELD_ITEM);
            itemModelGenerator.generateFlatItem(ModItems.DRAFTING_COMPASS.get(), ModelTemplates.FLAT_ITEM);
        }
    }

    private static final class TectonRecipeProvider extends FabricRecipeProvider {
        private TectonRecipeProvider(
                FabricPackOutput output,
                CompletableFuture<HolderLookup.Provider> registriesFuture
        ) {
            super(output, registriesFuture);
        }

        @Override
        protected RecipeProvider createRecipeProvider(
                HolderLookup.Provider registryLookup,
                BootstrapContext<Recipe<?>> recipeOutput,
                BootstrapContext<Advancement> advancementOutput
        ) {
            return new RecipeProvider(recipeOutput, advancementOutput) {
                @Override
                public void buildRecipes() {
                    registerTrowelRecipe(ModItems.COPPER_TROWEL.get(), Items.COPPER_INGOT);
                    registerTrowelRecipe(ModItems.IRON_TROWEL.get(), Items.IRON_INGOT);
                    registerTrowelRecipe(ModItems.GOLDEN_TROWEL.get(), Items.GOLD_INGOT);
                    registerTrowelRecipe(ModItems.DIAMOND_TROWEL.get(), Items.DIAMOND);
                    netheriteSmithing(ModItems.DIAMOND_TROWEL.get(), RecipeCategory.TOOLS, ModItems.NETHERITE_TROWEL.get());

                    registerSpatulaRecipe(ModItems.COPPER_SPATULA.get(), Items.COPPER_INGOT);
                    registerSpatulaRecipe(ModItems.IRON_SPATULA.get(), Items.IRON_INGOT);
                    registerSpatulaRecipe(ModItems.GOLDEN_SPATULA.get(), Items.GOLD_INGOT);
                    registerSpatulaRecipe(ModItems.DIAMOND_SPATULA.get(), Items.DIAMOND);
                    netheriteSmithing(ModItems.DIAMOND_SPATULA.get(), RecipeCategory.TOOLS, ModItems.NETHERITE_SPATULA.get());

                    registerMagnetRecipe("R L", null);
                    registerMagnetRecipe("L R", Constants.id("magnet_mirrored").toString());
                    registerTapeMeasureRecipe();
                    registerHardHatRecipe();
                    registerWrenchRecipe();
                    registerDraftingCompassRecipe();
                }

                private void registerTrowelRecipe(ItemLike result, Item material) {
                    shaped(RecipeCategory.TOOLS, result)
                            .define('S', Items.STICK)
                            .define('M', material)
                            .pattern("S  ")
                            .pattern(" MM")
                            .group("trowel")
                            .unlockedBy(getHasName(material), has(material))
                            .save(this.output);
                }

                private void registerSpatulaRecipe(ItemLike result, Item material) {
                    shaped(RecipeCategory.TOOLS, result)
                            .define('S', Items.STICK)
                            .define('M', material)
                            .pattern("M")
                            .pattern("S")
                            .group("spatula")
                            .unlockedBy(getHasName(material), has(material))
                            .save(this.output);
                }

                private void registerMagnetRecipe(String topRow, String customId) {
                    var builder = shaped(RecipeCategory.TOOLS, ModItems.MAGNET.get())
                            .define('R', Items.REDSTONE)
                            .define('L', Items.LAPIS_LAZULI)
                            .define('I', Items.IRON_INGOT)
                            .pattern(topRow)
                            .pattern("I I")
                            .pattern("III")
                            .group("magnet")
                            .unlockedBy(getHasName(Items.IRON_INGOT), has(Items.IRON_INGOT));
                    if (customId == null) {
                        builder.save(this.output);
                    } else {
                        builder.save(this.output, customId);
                    }
                }

                private void registerTapeMeasureRecipe() {
                    shaped(RecipeCategory.TOOLS, ModItems.TAPE_MEASURE.get())
                            .define('I', Items.IRON_INGOT)
                            .define('Y', Items.DYE.yellow())
                            .define('P', Items.PAPER)
                            .pattern(" I ")
                            .pattern("IYI")
                            .pattern("PI ")
                            .group("tape_measure")
                            .unlockedBy(getHasName(Items.IRON_INGOT), has(Items.IRON_INGOT))
                            .save(this.output);
                }

                private void registerHardHatRecipe() {
                    shaped(RecipeCategory.TOOLS, ModItems.HARD_HAT.get())
                            .define('I', Items.IRON_INGOT)
                            .define('Y', Items.DYE.yellow())
                            .define('L', Items.LEATHER)
                            .pattern("IYI")
                            .pattern("ILI")
                            .group("hard_hat")
                            .unlockedBy(getHasName(Items.IRON_INGOT), has(Items.IRON_INGOT))
                            .save(this.output);
                }

                private void registerWrenchRecipe() {
                    shaped(RecipeCategory.TOOLS, ModItems.WRENCH.get())
                            .define('I', Items.IRON_INGOT)
                            .pattern(" I ")
                            .pattern(" II")
                            .pattern("I  ")
                            .group("wrench")
                            .unlockedBy(getHasName(Items.IRON_INGOT), has(Items.IRON_INGOT))
                            .save(this.output);
                }

                private void registerDraftingCompassRecipe() {
                    shaped(RecipeCategory.TOOLS, ModItems.DRAFTING_COMPASS.get())
                            .define('I', Items.IRON_INGOT)
                            .define('N', Items.IRON_NUGGET)
                            .define('Y', Items.DYE.yellow())
                            .pattern(" I ")
                            .pattern("I I")
                            .pattern("N Y")
                            .group("drafting_compass")
                            .unlockedBy(getHasName(Items.IRON_INGOT), has(Items.IRON_INGOT))
                            .save(this.output);
                }
            };
        }

        @Override
        public String getName() {
            return "Tecton Recipes";
        }
    }
}
