package io.github.darkxwn.tecton.item.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;

/**
 * Persistent state stored on a {@code TapeMeasureItem} stack.
 */
public record TapeMeasureData(
        Mode mode,
        Optional<GlobalPos> pointA,
        Optional<GlobalPos> pointB
) {
    public static final TapeMeasureData DEFAULT = new TapeMeasureData(Mode.DISTANCE, Optional.empty(), Optional.empty());

    public static final Codec<TapeMeasureData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Mode.CODEC.optionalFieldOf("mode", Mode.DISTANCE).forGetter(TapeMeasureData::mode),
            GlobalPos.CODEC.optionalFieldOf("point_a").forGetter(TapeMeasureData::pointA),
            GlobalPos.CODEC.optionalFieldOf("point_b").forGetter(TapeMeasureData::pointB)
    ).apply(instance, TapeMeasureData::new));

    public static final StreamCodec<ByteBuf, TapeMeasureData> STREAM_CODEC = StreamCodec.composite(
            Mode.STREAM_CODEC,
            TapeMeasureData::mode,
            ByteBufCodecs.optional(GlobalPos.STREAM_CODEC),
            TapeMeasureData::pointA,
            ByteBufCodecs.optional(GlobalPos.STREAM_CODEC),
            TapeMeasureData::pointB,
            TapeMeasureData::new
    );

    public TapeMeasureData toggleMode() {
        return new TapeMeasureData(mode == Mode.DISTANCE ? Mode.MIDPOINT : Mode.DISTANCE, pointA, pointB);
    }

    public TapeMeasureData startMeasurement(GlobalPos a) {
        return new TapeMeasureData(mode, Optional.of(a), Optional.empty());
    }

    public TapeMeasureData withPointB(GlobalPos b) {
        return new TapeMeasureData(mode, pointA, Optional.of(b));
    }

    public TapeMeasureData clearPoints() {
        return new TapeMeasureData(mode, Optional.empty(), Optional.empty());
    }

    /**
     * Computes the symmetric midpoint block(s) between {@code a} and {@code b}.
     * Along a 1D span this yields 1 block for an odd block count and 2 blocks for an even block count.
     */
    public static MidpointResult computeMidpoint(BlockPos a, BlockPos b) {
        int minX = Math.floorDiv(a.getX() + b.getX(), 2);
        int maxX = Math.ceilDiv(a.getX() + b.getX(), 2);
        int minY = Math.floorDiv(a.getY() + b.getY(), 2);
        int maxY = Math.ceilDiv(a.getY() + b.getY(), 2);
        int minZ = Math.floorDiv(a.getZ() + b.getZ(), 2);
        int maxZ = Math.ceilDiv(a.getZ() + b.getZ(), 2);

        List<BlockPos> blocks = new ArrayList<>();
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    blocks.add(new BlockPos(x, y, z));
                }
            }
        }
        return new MidpointResult(new BlockPos(minX, minY, minZ), new BlockPos(maxX, maxY, maxZ), List.copyOf(blocks));
    }

    public record MidpointResult(BlockPos min, BlockPos max, List<BlockPos> blocks) {
    }

    public enum Mode implements StringRepresentable {
        DISTANCE("distance"),
        MIDPOINT("midpoint");

        public static final Codec<Mode> CODEC = StringRepresentable.fromEnum(Mode::values);
        public static final StreamCodec<ByteBuf, Mode> STREAM_CODEC = ByteBufCodecs.idMapper(
                ByIdMap.continuous(Mode::ordinal, values(), ByIdMap.OutOfBoundsStrategy.WRAP),
                Mode::ordinal
        );

        private final String serializedName;

        Mode(String serializedName) {
            this.serializedName = serializedName;
        }

        @Override
        public String getSerializedName() {
            return serializedName;
        }

        public String translationKey() {
            return "tooltip.tecton.tape_measure.mode." + serializedName;
        }
    }
}
