package io.github.darkxwn.tecton.platform;

import io.github.darkxwn.tecton.Constants;
import io.github.darkxwn.tecton.platform.services.IPlatformHelper;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class FabricPlatformHelper implements IPlatformHelper {
    @Override
    public String getPlatformName() {
        return "Fabric";
    }

    @Override
    public boolean isModLoaded(String modId) {
        return FabricLoader.getInstance().isModLoaded(modId);
    }

    @Override
    public boolean isDevelopmentEnvironment() {
        return FabricLoader.getInstance().isDevelopmentEnvironment();
    }

    @Override
    public <T> Supplier<DataComponentType<T>> registerDataComponent(
            String name,
            UnaryOperator<DataComponentType.Builder<T>> builder
    ) {
        Identifier id = Constants.id(name);
        DataComponentType<T> registered = Registry.register(
                BuiltInRegistries.DATA_COMPONENT_TYPE,
                id,
                builder.apply(DataComponentType.builder()).build()
        );
        return () -> registered;
    }

    @Override
    public <T extends Item> Supplier<T> registerItem(
            String name,
            Function<Item.Properties, T> factory,
            Item.Properties properties
    ) {
        Identifier id = Constants.id(name);
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
        T registered = Registry.register(BuiltInRegistries.ITEM, key, factory.apply(properties.setId(key)));
        return () -> registered;
    }

    @Override
    public <T extends Recipe<?>> Supplier<RecipeSerializer<T>> registerRecipeSerializer(
            String name,
            RecipeSerializer<T> serializer
    ) {
        Identifier id = Constants.id(name);
        RecipeSerializer<T> registered = Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, id, serializer);
        return () -> registered;
    }

    @Override
    public boolean canBreakBlock(Level level, Player player, BlockPos pos, BlockState state, BlockEntity blockEntity) {
        return PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(level, player, pos, state, blockEntity);
    }
}
