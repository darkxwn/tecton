package io.github.darkxwn.tecton.service;

import io.github.darkxwn.tecton.item.MagnetItem;
import io.github.darkxwn.tecton.platform.Services;
import java.util.List;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Pulls nearby item entities toward players carrying an active {@link MagnetItem}
 * in their inventory or an equipped accessory slot.
 */
public final class MagnetService {
    public static final double PULL_RADIUS = 6.0;
    private static final double PULL_RADIUS_SQR = PULL_RADIUS * PULL_RADIUS;
    private static final int SELF_THROW_GRACE_TICKS = 30;
    private static final double PULL_SPEED = 0.55;

    private MagnetService() {
    }

    public static void tickServer(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if ((player.tickCount & 1) != 0) {
                continue;
            }
            tickPlayer(player);
        }
    }

    private static void tickPlayer(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator() || player.isShiftKeyDown()) {
            return;
        }
        if (!hasActiveMagnet(player)) {
            return;
        }

        ServerLevel level = player.level();
        AABB searchBox = player.getBoundingBox().inflate(PULL_RADIUS);
        List<ItemEntity> items = level.getEntitiesOfClass(ItemEntity.class, searchBox, Entity::isAlive);
        if (items.isEmpty()) {
            return;
        }

        Vec3 target = player.position().add(0.0, 0.5, 0.0);
        Inventory inventory = player.getInventory();

        for (ItemEntity itemEntity : items) {
            if (!canPull(player, inventory, itemEntity)) {
                continue;
            }

            Vec3 delta = target.subtract(itemEntity.position());
            double distSqr = delta.lengthSqr();
            if (distSqr > PULL_RADIUS_SQR || distSqr < 1.0E-4) {
                continue;
            }

            if (distSqr <= 1.2) {
                itemEntity.setDeltaMovement(delta.scale(0.65));
            } else {
                itemEntity.setDeltaMovement(delta.normalize().scale(PULL_SPEED));
            }
            itemEntity.needsSync = true;
        }
    }

    private static boolean canPull(ServerPlayer player, Inventory inventory, ItemEntity itemEntity) {
        if (itemEntity.hasPickUpDelay()) {
            return false;
        }
        Entity owner = itemEntity.getOwner();
        if (owner != null && owner.getUUID().equals(player.getUUID()) && itemEntity.tickCount < SELF_THROW_GRACE_TICKS) {
            return false;
        }
        return canFitInInventory(inventory, itemEntity.getItem());
    }

    private static boolean hasActiveMagnet(ServerPlayer player) {
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (MagnetItem.isEnabled(inventory.getItem(i))) {
                return true;
            }
        }
        return Services.ACCESSORIES.findFirstEquipped(player, MagnetItem::isEnabled).isPresent();
    }

    private static boolean canFitInInventory(Inventory inventory, ItemStack incoming) {
        if (incoming.isEmpty()) {
            return false;
        }
        for (ItemStack slotStack : inventory.getNonEquipmentItems()) {
            if (slotStack.isEmpty()) {
                return true;
            }
            if (ItemStack.isSameItemSameComponents(slotStack, incoming)
                    && slotStack.getCount() < slotStack.getMaxStackSize()) {
                return true;
            }
        }
        return false;
    }
}
