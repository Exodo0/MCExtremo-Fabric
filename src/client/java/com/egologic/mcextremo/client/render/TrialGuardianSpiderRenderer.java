package com.egologic.mcextremo.client.render;

import com.egologic.mcextremo.content.entity.boss.TrialGuardianSpiderEntity;
import net.minecraft.client.render.entity.EntityRendererFactory;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public class TrialGuardianSpiderRenderer extends GeoEntityRenderer<TrialGuardianSpiderEntity> {
    public TrialGuardianSpiderRenderer(EntityRendererFactory.Context renderManager) {
        super(renderManager, new TrialGuardianSpiderModel());
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
        this.shadowRadius = 0.8f;
    }
}
