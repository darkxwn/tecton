package io.github.darkxwn.tecton;

import io.github.darkxwn.tecton.registry.ModItems;
import io.github.darkxwn.tecton.service.MagnetService;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

public class TectonFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        TectonCommon.init();

        ResourceKey<CreativeModeTab> tabKey = ResourceKey.create(Registries.CREATIVE_MODE_TAB, Constants.id("main"));
        Registry.register(
                BuiltInRegistries.CREATIVE_MODE_TAB,
                tabKey,
                FabricCreativeModeTab.builder()
                        .title(Component.translatable("itemGroup.tecton.main"))
                        .icon(() -> new ItemStack(ModItems.IRON_TROWEL.get()))
                        .displayItems((parameters, output) ->
                                ModItems.allItems().forEach(item -> output.accept(item.get())))
                        .build()
        );

        ServerTickEvents.END_SERVER_TICK.register(MagnetService::tickServer);
    }
}
