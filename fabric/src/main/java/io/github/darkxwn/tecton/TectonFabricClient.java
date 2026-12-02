package io.github.darkxwn.tecton;

import io.github.darkxwn.tecton.client.DraftingCompassRenderer;
import io.github.darkxwn.tecton.client.TapeMeasureRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;

public class TectonFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        LevelRenderEvents.BEFORE_GIZMOS.register(context -> {
            TapeMeasureRenderer.render();
            DraftingCompassRenderer.render();
        });
    }
}
