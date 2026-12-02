package io.github.darkxwn.tecton;

import io.github.darkxwn.tecton.item.DraftingCompassItem;
import io.github.darkxwn.tecton.item.GreeneryPouchItem;
import io.github.darkxwn.tecton.item.TapeMeasureItem;
import io.github.darkxwn.tecton.network.ToolScrollPayload;
import io.github.darkxwn.tecton.registry.ModItems;
import io.github.darkxwn.tecton.service.HardHatService;
import io.github.darkxwn.tecton.service.MagnetService;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.item.v1.EnchantmentEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.util.TriState;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;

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

        PayloadTypeRegistry.serverboundPlay().register(
                ToolScrollPayload.TYPE,
                ToolScrollPayload.STREAM_CODEC
        );
        ServerPlayNetworking.registerGlobalReceiver(
                ToolScrollPayload.TYPE,
                (payload, context) -> context.server().execute(() ->
                        handleToolScroll(context.player(), payload.delta()))
        );

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            MagnetService.tickServer(server);
            HardHatService.tickServer(server);
        });

        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (HardHatService.shouldNegateDamage(entity, source)) {
                entity.level().playSound(
                        null,
                        entity.getX(),
                        entity.getY(),
                        entity.getZ(),
                        SoundEvents.SHIELD_BLOCK.value(),
                        entity.getSoundSource(),
                        0.6F,
                        1.4F
                );
                return false;
            }
            return true;
        });

        PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) ->
                GreeneryPouchItem.handlePlantBroken(level, player, state));

        EnchantmentEvents.ALLOW_ENCHANTING.register((enchantment, target, enchantingContext) -> {
            if (target.getItem() instanceof GreeneryPouchItem && !enchantment.is(Enchantments.UNBREAKING)) {
                return TriState.FALSE;
            }
            return TriState.DEFAULT;
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                clearTemporaryMarkers(handler.getPlayer()));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
                clearTemporaryMarkers(handler.getPlayer()));
    }

    private static void handleToolScroll(ServerPlayer player, int delta) {
        if (tryHandleScrollOnStack(player, player.getMainHandItem(), delta)) {
            return;
        }
        tryHandleScrollOnStack(player, player.getOffhandItem(), delta);
    }

    private static boolean tryHandleScrollOnStack(ServerPlayer player, ItemStack stack, int delta) {
        if (stack.getItem() instanceof DraftingCompassItem
                && DraftingCompassItem.getData(stack).center().isPresent()) {
            DraftingCompassItem.adjustRadius(player, delta);
            return true;
        }
        if (stack.getItem() instanceof GreeneryPouchItem) {
            GreeneryPouchItem.toggleRadius(player);
            return true;
        }
        return false;
    }

    private static void clearTemporaryMarkers(Player player) {
        TapeMeasureItem.clearAllInInventory(player);
        DraftingCompassItem.clearAllInInventory(player);
    }
}
