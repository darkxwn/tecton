package io.github.darkxwn.tecton.item;

import io.github.darkxwn.tecton.Constants;
import io.github.darkxwn.tecton.platform.Services;
import io.github.darkxwn.tecton.registry.ModItems;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;

/**
 * Builder hard hat without durability. Equips in the head slot or Trinkets' {@code head/hat} slot
 * (visually overriding any helmet underneath), adds +1.5 block reach, and blocks falling anvil
 * and stalactite damage.
 */
public class HardHatItem extends Item {
    public static final ResourceKey<EquipmentAsset> EQUIPMENT_ASSET =
            ResourceKey.create(EquipmentAssets.ROOT_ID, Constants.id("hard_hat"));
    public static final Identifier HEAD_REACH_MODIFIER_ID = Constants.id("hard_hat_reach");
    public static final double BLOCK_REACH_BONUS = 1.5;

    public HardHatItem(Properties properties) {
        super(properties
                .stacksTo(1)
                .component(
                        DataComponents.EQUIPPABLE,
                        Equippable.builder(EquipmentSlot.HEAD)
                                .setAsset(EQUIPMENT_ASSET)
                                .setEquipSound(SoundEvents.ARMOR_EQUIP_IRON)
                                .setDamageOnHurt(false)
                                .build()
                )
                .attributes(ItemAttributeModifiers.builder()
                        .add(
                                Attributes.BLOCK_INTERACTION_RANGE,
                                new AttributeModifier(
                                        HEAD_REACH_MODIFIER_ID,
                                        BLOCK_REACH_BONUS,
                                        AttributeModifier.Operation.ADD_VALUE
                                ),
                                EquipmentSlotGroup.HEAD
                        )
                        .build()
                ));
    }

    public static boolean isHardHat(ItemStack stack) {
        return stack.is(ModItems.HARD_HAT.get());
    }

    public static boolean isWearingInHeadSlot(LivingEntity entity) {
        return isHardHat(entity.getItemBySlot(EquipmentSlot.HEAD));
    }

    public static boolean isWearingInAccessorySlot(LivingEntity entity) {
        if (!(entity instanceof Player player) || !Services.ACCESSORIES.isAvailable()) {
            return false;
        }
        return Services.ACCESSORIES.findFirstEquipped(player, HardHatItem::isHardHat).isPresent();
    }

    public static boolean isWearing(LivingEntity entity) {
        return isWearingInHeadSlot(entity) || isWearingInAccessorySlot(entity);
    }

    @Override
    public void appendHoverText(
            ItemStack stack,
            TooltipContext context,
            TooltipDisplay tooltipDisplay,
            Consumer<Component> tooltipAdder,
            TooltipFlag flag
    ) {
        tooltipAdder.accept(Component.translatable("item.tecton.hard_hat.desc").withStyle(ChatFormatting.GRAY));
    }
}
