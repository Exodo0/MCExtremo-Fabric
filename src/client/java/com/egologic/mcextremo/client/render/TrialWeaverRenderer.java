package com.egologic.mcextremo.client.render;

import com.egologic.mcextremo.MCExtremo;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public final class TrialWeaverRenderer<T extends MobEntity & GeoEntity> extends GeoEntityRenderer<T> {
    public TrialWeaverRenderer(EntityRendererFactory.Context context, float scale) {
        super(context, new WeaverModel<>());
        withScale(scale);
        shadowRadius = scale * .8f;
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    private static final class WeaverModel<T extends MobEntity & GeoEntity> extends GeoModel<T> {
        private static final Identifier MODEL = new Identifier(MCExtremo.MOD_ID, "geo/trial_guardian_spider.geo.json");
        private static final Identifier TEXTURE = new Identifier(MCExtremo.MOD_ID, "textures/entity/trial_guardian_spider.png");
        private static final Identifier ANIMATION = new Identifier(MCExtremo.MOD_ID, "animations/trial_guardian_spider.animation.json");
        @Override public Identifier getModelResource(T entity) { return MODEL; }
        @Override public Identifier getTextureResource(T entity) { return TEXTURE; }
        @Override public Identifier getAnimationResource(T entity) { return ANIMATION; }
    }
}
