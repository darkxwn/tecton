package io.github.darkxwn.tecton.client;

import io.github.darkxwn.tecton.item.TapeMeasureItem;
import io.github.darkxwn.tecton.item.component.TapeMeasureData;
import io.github.darkxwn.tecton.item.component.TapeMeasureData.MidpointResult;
import io.github.darkxwn.tecton.item.component.TapeMeasureData.Mode;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.TextGizmo;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Renders 3D block markers, connecting line, and midpoint highlights for {@link TapeMeasureItem}
 * held by the local player and nearby players in multiplayer.
 */
public final class TapeMeasureRenderer {
    private static final double MAX_SHARED_RENDER_DIST_SQR = 160.0 * 160.0;

    private static final int POINT_A_STROKE = 0xFFFFC107;
    private static final int POINT_A_FILL = 0x40FFC107;
    private static final int POINT_B_STROKE = 0xFF00E5FF;
    private static final int POINT_B_FILL = 0x4000E5FF;
    private static final int MIDPOINT_STROKE = 0xFF22C55E;
    private static final int MIDPOINT_FILL = 0x5522C55E;
    private static final int LINE_COLOR = 0xE6FFFFFF;
    private static final int LABEL_COLOR = 0xFFFFFFFF;

    private TapeMeasureRenderer() {
    }

    public static void render() {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        Player localPlayer = minecraft.player;
        if (level == null || localPlayer == null) {
            return;
        }

        ResourceKey<Level> currentDim = level.dimension();
        for (Player targetPlayer : level.players()) {
            if (targetPlayer != localPlayer && targetPlayer.isSpectator()) {
                continue;
            }
            ItemStack heldTape = findHeldTapeMeasure(targetPlayer);
            if (!heldTape.isEmpty()) {
                renderForPlayer(targetPlayer, localPlayer, currentDim, heldTape);
            }
        }
    }

    private static void renderForPlayer(
            Player owner,
            Player localPlayer,
            ResourceKey<Level> currentDim,
            ItemStack heldTape
    ) {
        TapeMeasureData data = TapeMeasureItem.getData(heldTape);
        if (data.pointA().isEmpty()) {
            return;
        }

        GlobalPos globalA = data.pointA().get();
        if (!globalA.dimension().equals(currentDim)) {
            return;
        }

        boolean isLocal = owner == localPlayer;
        BlockPos posA = globalA.pos();
        if (!isLocal && posA.distSqr(localPlayer.blockPosition()) > MAX_SHARED_RENDER_DIST_SQR) {
            return;
        }

        Gizmos.cuboid(posA, 0.008F, GizmoStyle.strokeAndFill(POINT_A_STROKE, 2.5F, POINT_A_FILL));

        if (data.pointB().isEmpty()) {
            if (!isLocal) {
                renderLabel(owner.getName().getString(), Vec3.atCenterOf(posA).add(0.0, 0.75, 0.0));
            }
            return;
        }

        GlobalPos globalB = data.pointB().get();
        if (!globalB.dimension().equals(currentDim)) {
            return;
        }

        BlockPos posB = globalB.pos();
        Gizmos.cuboid(posB, 0.008F, GizmoStyle.strokeAndFill(POINT_B_STROKE, 2.5F, POINT_B_FILL));

        Vec3 centerA = Vec3.atCenterOf(posA);
        Vec3 centerB = Vec3.atCenterOf(posB);
        Gizmos.line(centerA, centerB, LINE_COLOR, 3.0F);

        if (data.mode() == Mode.DISTANCE) {
            int spanX = Math.abs(posB.getX() - posA.getX()) + 1;
            int spanY = Math.abs(posB.getY() - posA.getY()) + 1;
            int spanZ = Math.abs(posB.getZ() - posA.getZ()) + 1;
            double distance = Math.sqrt(posA.distSqr(posB));
            String dimensions = String.format(Locale.ROOT, "%d x %d x %d (%.1f)", spanX, spanY, spanZ, distance);
            String label = isLocal ? dimensions : owner.getName().getString() + " | " + dimensions;
            Vec3 labelPos = centerA.add(centerB).scale(0.5).add(0.0, 0.55, 0.0);
            renderLabel(label, labelPos);
        } else {
            MidpointResult midpoint = TapeMeasureData.computeMidpoint(posA, posB);
            GizmoStyle midpointStyle = GizmoStyle.strokeAndFill(MIDPOINT_STROKE, 3.0F, MIDPOINT_FILL);
            for (BlockPos centerBlock : midpoint.blocks()) {
                Gizmos.cuboid(centerBlock, 0.014F, midpointStyle).setAlwaysOnTop();
            }
            if (!isLocal && !midpoint.blocks().isEmpty()) {
                Vec3 midpointLabelPos = Vec3.atCenterOf(midpoint.min())
                        .add(Vec3.atCenterOf(midpoint.max()))
                        .scale(0.5)
                        .add(0.0, 0.8, 0.0);
                renderLabel(owner.getName().getString(), midpointLabelPos);
            }
        }
    }

    private static void renderLabel(String text, Vec3 position) {
        Gizmos.billboardText(
                text,
                position,
                TextGizmo.Style.forColorAndCentered(LABEL_COLOR).withScale(0.45F)
        ).setAlwaysOnTop();
    }

    private static ItemStack findHeldTapeMeasure(Player player) {
        ItemStack main = player.getMainHandItem();
        if (main.getItem() instanceof TapeMeasureItem) {
            return main;
        }
        ItemStack offhand = player.getOffhandItem();
        if (offhand.getItem() instanceof TapeMeasureItem) {
            return offhand;
        }
        return ItemStack.EMPTY;
    }
}
