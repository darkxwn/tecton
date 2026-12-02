package io.github.darkxwn.tecton.item.component;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;

/**
 * Operating mode for {@code WrenchItem}, cycled with Shift + Right-Click.
 */
public enum WrenchMode implements StringRepresentable {
    ROTATE("rotate"),
    FLIP("flip"),
    SHAPE("shape");

    public static final Codec<WrenchMode> CODEC = StringRepresentable.fromEnum(WrenchMode::values);
    public static final StreamCodec<ByteBuf, WrenchMode> STREAM_CODEC = ByteBufCodecs.idMapper(
            ByIdMap.continuous(WrenchMode::ordinal, values(), ByIdMap.OutOfBoundsStrategy.WRAP),
            WrenchMode::ordinal
    );

    private final String serializedName;

    WrenchMode(String serializedName) {
        this.serializedName = serializedName;
    }

    public WrenchMode next() {
        return switch (this) {
            case ROTATE -> FLIP;
            case FLIP -> SHAPE;
            case SHAPE -> ROTATE;
        };
    }

    @Override
    public String getSerializedName() {
        return serializedName;
    }

    public String translationKey() {
        return "tooltip.tecton.wrench.mode." + serializedName;
    }
}
