package io.github.darkxwn.tecton.network;

import io.github.darkxwn.tecton.Constants;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client-to-server payload sent when Shift-scrolling while holding a scroll-adjustable Tecton tool
 * (such as {@code DraftingCompassItem} or {@code GreeneryPouchItem}).
 */
public record ToolScrollPayload(int delta) implements CustomPacketPayload {
    public static final Type<ToolScrollPayload> TYPE = new Type<>(Constants.id("tool_scroll"));

    public static final StreamCodec<ByteBuf, ToolScrollPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT,
            ToolScrollPayload::delta,
            ToolScrollPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
