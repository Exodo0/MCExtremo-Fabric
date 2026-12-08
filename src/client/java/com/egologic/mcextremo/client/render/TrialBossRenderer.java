package com.egologic.mcextremo.client.render;

import com.egologic.mcextremo.content.entity.boss.TrialBossEntity;
import net.minecraft.client.render.entity.EntityRendererFactory;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public class TrialBossRenderer extends GeoEntityRenderer<TrialBossEntity> {
    public TrialBossRenderer(EntityRendererFactory.Context renderManager) {
        super(renderManager, new TrialBossModel());
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
        this.shadowRadius = 0.75f;
    }
}
