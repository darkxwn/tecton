package io.github.darkxwn.tecton;

import io.github.darkxwn.tecton.platform.Services;
import io.github.darkxwn.tecton.registry.ModDataComponents;
import io.github.darkxwn.tecton.registry.ModItems;

/**
 * Shared loader-independent mod initialization entry point.
 */
public final class TectonCommon {
    private TectonCommon() {
    }

    public static void init() {
        Constants.LOG.info(
                "Initializing {} on {} ({})",
                Constants.MOD_NAME,
                Services.PLATFORM.getPlatformName(),
                Services.PLATFORM.getEnvironmentName()
        );
        ModDataComponents.init();
        ModItems.init();
    }
}
