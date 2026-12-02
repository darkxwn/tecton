package io.github.darkxwn.tecton.client;

import io.github.darkxwn.tecton.item.DraftingCompassItem;
import io.github.darkxwn.tecton.item.component.DraftingCompassData;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
 * Renders 3D circle perimeter highlights and center marker for {@link DraftingCompassItem}
 * held by the local player and nearby players in multiplayer.
 */
public final class DraftingCompassRenderer {
    private static final double MAX_SHARED_RENDER_DIST_SQR = 160.0 * 160.0;
    private static final int MAX_CACHE_ENTRIES = 32;

    private static final int CENTER_STROKE = 0xFFFFC107;
    private static final int CENTER_FILL = 0x45FFC107;
    private static final int LOCAL_CIRCLE_STROKE = 0xFF00E5FF;
    private static final int LOCAL_CIRCLE_FILL = 0x3500E5FF;
    private static final int OTHER_CIRCLE_STROKE = 0xD038BDF8;
    private static final int OTHER_CIRCLE_FILL = 0x2638BDF8;
    private static final int LABEL_COLOR = 0xFFFFFFFF;

    private static final Map<CircleKey, List<BlockPos>> CIRCLE_CACHE = new HashMap<>();

    private DraftingCompassRenderer() {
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
            ItemStack heldCompass = DraftingCompassItem.findHeldCompass(targetPlayer);
            if (!heldCompass.isEmpty()) {
                renderForPlayer(targetPlayer, localPlayer, currentDim, heldCompass);
            }
        }
    }

    private static void renderForPlayer(
            Player owner,
            Player localPlayer,
            ResourceKey<Level> currentDim,
            ItemStack heldCompass
    ) {
        DraftingCompassData data = DraftingCompassItem.getData(heldCompass);
        if (data.center().isEmpty()) {
            return;
        }

        GlobalPos globalCenter = data.center().get();
        if (!globalCenter.dimension().equals(currentDim)) {
            return;
        }

        boolean isLocal = owner == localPlayer;
        BlockPos center = globalCenter.pos();
        if (!isLocal && center.distSqr(localPlayer.blockPosition()) > MAX_SHARED_RENDER_DIST_SQR) {
            return;
        }

        int radius = data.radius();
        List<BlockPos> circleBlocks = getCachedCircle(center, radius);

        Gizmos.cuboid(center, 0.012F, GizmoStyle.strokeAndFill(CENTER_STROKE, 2.5F, CENTER_FILL));

        GizmoStyle circleStyle = GizmoStyle.strokeAndFill(
                isLocal ? LOCAL_CIRCLE_STROKE : OTHER_CIRCLE_STROKE,
                2.0F,
                isLocal ? LOCAL_CIRCLE_FILL : OTHER_CIRCLE_FILL
        );
        for (BlockPos blockPos : circleBlocks) {
            Gizmos.cuboid(blockPos, 0.006F, circleStyle);
        }

        String baseLabel = "R=" + radius + " (D=" + (radius * 2 + 1) + ")";
        String label = isLocal ? baseLabel : owner.getName().getString() + " | " + baseLabel;
        Gizmos.billboardText(
                label,
                Vec3.atCenterOf(center).add(0.0, 0.95, 0.0),
                TextGizmo.Style.forColorAndCentered(LABEL_COLOR).withScale(0.45F)
        ).setAlwaysOnTop();
    }

    private static List<BlockPos> getCachedCircle(BlockPos center, int radius) {
        CircleKey key = new CircleKey(center, radius);
        List<BlockPos> cached = CIRCLE_CACHE.get(key);
        if (cached != null) {
            return cached;
        }
        if (CIRCLE_CACHE.size() >= MAX_CACHE_ENTRIES) {
            CIRCLE_CACHE.clear();
        }
        List<BlockPos> computed = DraftingCompassData.computeCircle(center, radius);
        CIRCLE_CACHE.put(key, computed);
        return computed;
    }

    private record CircleKey(BlockPos center, int radius) {
    }
}
