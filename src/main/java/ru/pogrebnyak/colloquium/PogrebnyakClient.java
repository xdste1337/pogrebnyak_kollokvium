package ru.pogrebnyak.colloquium;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;

public class PogrebnyakClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        // Client-only registration: dedicated servers must not load rendering classes.
        EntityModelLayerRegistry.registerModelLayer(PogrebnyakModel.LAYER, PogrebnyakModel::getTexturedModelData);
        EntityModelLayerRegistry.registerModelLayer(PogrebnyakModel.MAGIC_CIRCLE_LAYER, PogrebnyakModel::getMagicCircleModelData);
        EntityRendererRegistry.register(PogrebnyakMod.POGREBNYAK, PogrebnyakRenderer::new);
    }
}
