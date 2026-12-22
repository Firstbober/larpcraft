package com.firstbober.larpcraft.mobs.client.render;

import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.entity.LivingEntity;

/** The silverfish with its own mesh, a 0.3 shadow and the 180 degree death roll of a low body. */
public class SilverfishEntityRenderer extends LivingEntityRenderer {
    static final float SHADOW_RADIUS = 0.3F;

    public SilverfishEntityRenderer() {
        super(new SilverfishEntityModel(), SHADOW_RADIUS);
    }

    @Override
    protected float getDeathYaw(LivingEntity entity) {
        return 180.0F;
    }
}
