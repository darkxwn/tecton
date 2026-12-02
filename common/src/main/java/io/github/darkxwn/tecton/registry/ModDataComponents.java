package io.github.darkxwn.tecton.registry;

import com.mojang.serialization.Codec;
import io.github.darkxwn.tecton.item.component.DraftingCompassData;
import io.github.darkxwn.tecton.item.component.GreeneryPouchData;
import io.github.darkxwn.tecton.item.component.TapeMeasureData;
import io.github.darkxwn.tecton.item.component.WrenchMode;
import io.github.darkxwn.tecton.platform.Services;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.codec.ByteBufCodecs;

public final class ModDataComponents {
    public static final Supplier<DataComponentType<Boolean>> MAGNET_ENABLED = Services.PLATFORM.registerDataComponent(
            "magnet_enabled",
            builder -> builder.persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL)
    );

    public static final Supplier<DataComponentType<TapeMeasureData>> TAPE_MEASURE_DATA = Services.PLATFORM.registerDataComponent(
            "tape_measure_data",
            builder -> builder.persistent(TapeMeasureData.CODEC).networkSynchronized(TapeMeasureData.STREAM_CODEC)
    );

    public static final Supplier<DataComponentType<WrenchMode>> WRENCH_MODE = Services.PLATFORM.registerDataComponent(
            "wrench_mode",
            builder -> builder.persistent(WrenchMode.CODEC).networkSynchronized(WrenchMode.STREAM_CODEC)
    );

    public static final Supplier<DataComponentType<DraftingCompassData>> DRAFTING_COMPASS_DATA =
            Services.PLATFORM.registerDataComponent(
                    "drafting_compass_data",
                    builder -> builder.persistent(DraftingCompassData.CODEC)
                            .networkSynchronized(DraftingCompassData.STREAM_CODEC)
            );

    public static final Supplier<DataComponentType<GreeneryPouchData>> GREENERY_POUCH_DATA =
            Services.PLATFORM.registerDataComponent(
                    "greenery_pouch_data",
                    builder -> builder.persistent(GreeneryPouchData.CODEC)
                            .networkSynchronized(GreeneryPouchData.STREAM_CODEC)
            );

    private ModDataComponents() {
    }

    public static void init() {
        // Ensures static component registration executes during mod initialization.
    }
}
