package io.github.darkxwn.tecton.item.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;

/**
 * Persistent mode and radius stored on a {@code GreeneryPouchItem} stack.
 */
public record GreeneryPouchData(Mode mode, Radius radius) {
    public static final GreeneryPouchData DEFAULT = new GreeneryPouchData(Mode.CREATE, Radius.SINGLE);

    public static final Codec<GreeneryPouchData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Mode.CODEC.optionalFieldOf("mode", Mode.CREATE).forGetter(GreeneryPouchData::mode),
            Radius.CODEC.optionalFieldOf("radius", Radius.SINGLE).forGetter(GreeneryPouchData::radius)
    ).apply(instance, GreeneryPouchData::new));

    public static final StreamCodec<ByteBuf, GreeneryPouchData> STREAM_CODEC = StreamCodec.composite(
            Mode.STREAM_CODEC,
            GreeneryPouchData::mode,
            Radius.STREAM_CODEC,
            GreeneryPouchData::radius,
            GreeneryPouchData::new
    );

    public GreeneryPouchData cycleMode() {
        return new GreeneryPouchData(mode.next(), radius);
    }

    public GreeneryPouchData toggleRadius() {
        return new GreeneryPouchData(mode, radius.toggle());
    }

    public enum Mode implements StringRepresentable {
        CREATE("create"),
        SOW("sow"),
        CLEAR("clear");

        public static final Codec<Mode> CODEC = StringRepresentable.fromEnum(Mode::values);
        public static final StreamCodec<ByteBuf, Mode> STREAM_CODEC = ByteBufCodecs.idMapper(
                ByIdMap.continuous(Mode::ordinal, values(), ByIdMap.OutOfBoundsStrategy.WRAP),
                Mode::ordinal
        );

        private final String serializedName;

        Mode(String serializedName) {
            this.serializedName = serializedName;
        }

        public Mode next() {
            return switch (this) {
                case CREATE -> SOW;
                case SOW -> CLEAR;
                case CLEAR -> CREATE;
            };
        }

        @Override
        public String getSerializedName() {
            return serializedName;
        }

        public String translationKey() {
            return "tooltip.tecton.greenery_pouch.mode." + serializedName;
        }
    }

    public enum Radius implements StringRepresentable {
        SINGLE("1x1", 0),
        AREA_3X3("3x3", 1);

        public static final Codec<Radius> CODEC = StringRepresentable.fromEnum(Radius::values);
        public static final StreamCodec<ByteBuf, Radius> STREAM_CODEC = ByteBufCodecs.idMapper(
                ByIdMap.continuous(Radius::ordinal, values(), ByIdMap.OutOfBoundsStrategy.WRAP),
                Radius::ordinal
        );

        private final String serializedName;
        private final int blockRadius;

        Radius(String serializedName, int blockRadius) {
            this.serializedName = serializedName;
            this.blockRadius = blockRadius;
        }

        public int blockRadius() {
            return blockRadius;
        }

        public Radius toggle() {
            return this == SINGLE ? AREA_3X3 : SINGLE;
        }

        @Override
        public String getSerializedName() {
            return serializedName;
        }

        public String translationKey() {
            return "tooltip.tecton.greenery_pouch.radius." + serializedName;
        }
    }
}
