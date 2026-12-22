package com.firstbober.larpcraft.mobs.client.render;

import net.minecraft.client.render.entity.SpiderEntityRenderer;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.SpiderEntity;
import org.lwjgl.opengl.GL11;

/**
 * The cave spider: Beta's spider mesh scaled to 0.7, with 26.4.1's cave spider skin and eye pass in place of
 * the spider's. {@code ModelPart} only takes integer box sizes, so the scale lives on the renderer.
 */
public class CaveSpiderEntityRenderer extends SpiderEntityRenderer {
    static final float SHADOW_RADIUS = 0.56F;
    static final float SCALE = 0.7F;
    static final String EYES = "/assets/larpcraft-mobs/stationapi/textures/entity/spider_eyes.png";

    public CaveSpiderEntityRenderer() {
        this.shadowRadius = SHADOW_RADIUS;
    }

    @Override
    protected void applyScale(LivingEntity entity, float scale) {
        GL11.glScalef(SCALE, SCALE, SCALE);
    }

    /** The eye pass fades in with darkness, as the spider's does, over this skin's own eyes texture. */
    @Override
    protected boolean bindTexture(SpiderEntity spider, int layer, float tickDelta) {
        if (layer != 0) return false;
        this.bindTexture(EYES);
        float alpha = (1.0F - spider.getBrightnessAtEyes(1.0F)) * 0.5F;
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, alpha);
        return true;
    }
}
