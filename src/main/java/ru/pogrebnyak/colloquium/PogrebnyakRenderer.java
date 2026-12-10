package ru.pogrebnyak.colloquium;

import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.util.Identifier;

public class PogrebnyakRenderer extends MobEntityRenderer<PogrebnyakEntity, PogrebnyakModel> {
    private static final Identifier TEXTURE = Identifier.of("pogrebnyak", "textures/entity/pogrebnyak.png");
    private static final Identifier BOSS_TEXTURE = Identifier.of("pogrebnyak", "textures/entity/pogrebnyak_boss.png");

    public PogrebnyakRenderer(EntityRendererFactory.Context context) {
        super(context, new PogrebnyakModel(context.getPart(PogrebnyakModel.LAYER)), 0.45f);
        addFeature(new PogrebnyakAppearanceFeature(this));
        addFeature(new PogrebnyakMagicCircleFeature(this, context.getPart(PogrebnyakModel.MAGIC_CIRCLE_LAYER)));
        addFeature(new PogrebnyakBossEyesFeature(this));
    }

    @Override
    public Identifier getTexture(PogrebnyakEntity entity) {
        // The tracked boss-phase flag is sent to clients and selects the alternate skin.
return entity.isBossFight() ? BOSS_TEXTURE : TEXTURE;
    }
}
