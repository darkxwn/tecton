package io.github.darkxwn.tecton.item.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;

/**
 * Persistent state stored on a {@code DraftingCompassItem} stack.
 */
public record DraftingCompassData(
        Optional<GlobalPos> center,
        int radius
) {
    public static final int MIN_RADIUS = 1;
    public static final int DEFAULT_RADIUS = 3;
    public static final int MAX_RADIUS = 64;

    public static final DraftingCompassData DEFAULT = new DraftingCompassData(Optional.empty(), DEFAULT_RADIUS);

    public static final Codec<DraftingCompassData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            GlobalPos.CODEC.optionalFieldOf("center").forGetter(DraftingCompassData::center),
            Codec.INT.optionalFieldOf("radius", DEFAULT_RADIUS).forGetter(DraftingCompassData::radius)
    ).apply(instance, DraftingCompassData::new));

    public static final StreamCodec<ByteBuf, DraftingCompassData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.optional(GlobalPos.STREAM_CODEC),
            DraftingCompassData::center,
            ByteBufCodecs.VAR_INT,
            DraftingCompassData::radius,
            DraftingCompassData::new
    );

    public DraftingCompassData {
        radius = clampRadius(radius);
    }

    public static int clampRadius(int radius) {
        return Mth.clamp(radius, MIN_RADIUS, MAX_RADIUS);
    }

    public DraftingCompassData withCenter(GlobalPos pos) {
        return new DraftingCompassData(Optional.of(pos), DEFAULT_RADIUS);
    }

    public DraftingCompassData withRadius(int nextRadius) {
        return new DraftingCompassData(center, clampRadius(nextRadius));
    }

    public DraftingCompassData clearCenter() {
        return DEFAULT;
    }

    /**
     * Generates a symmetric 1-block-thick horizontal circle around {@code center} using the
     * midpoint circle algorithm.
     */
    public static List<BlockPos> computeCircle(BlockPos center, int radius) {
        int r = clampRadius(radius);
        int cx = center.getX();
        int cy = center.getY();
        int cz = center.getZ();

        Set<BlockPos> blocks = new LinkedHashSet<>();
        int x = r;
        int z = 0;
        int err = 1 - r;

        while (x >= z) {
            addSymmetricOctants(blocks, cx, cy, cz, x, z);
            z++;
            if (err <= 0) {
                err += 2 * z + 1;
            } else {
                x--;
                err += 2 * (z - x) + 1;
            }
        }
        return List.copyOf(blocks);
    }

    private static void addSymmetricOctants(Set<BlockPos> out, int cx, int cy, int cz, int x, int z) {
        out.add(new BlockPos(cx + x, cy, cz + z));
        out.add(new BlockPos(cx + z, cy, cz + x));
        out.add(new BlockPos(cx - x, cy, cz + z));
        out.add(new BlockPos(cx - z, cy, cz + x));
        out.add(new BlockPos(cx + x, cy, cz - z));
        out.add(new BlockPos(cx + z, cy, cz - x));
        out.add(new BlockPos(cx - x, cy, cz - z));
        out.add(new BlockPos(cx - z, cy, cz - x));
    }
}
