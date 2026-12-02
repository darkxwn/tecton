package io.github.darkxwn.tecton.network;

import io.github.darkxwn.tecton.Constants;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client-to-server payload sent when Shift-scrolling while holding a {@code DraftingCompassItem}.
 */
public record DraftingCompassScrollPayload(int delta) implements CustomPacketPayload {
    public static final Type<DraftingCompassScrollPayload> TYPE =
            new Type<>(Constants.id("drafting_compass_scroll"));

    public static final StreamCodec<ByteBuf, DraftingCompassScrollPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT,
            DraftingCompassScrollPayload::delta,
            DraftingCompassScrollPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
