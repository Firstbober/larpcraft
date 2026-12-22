package com.firstbober.larpcraft.mobs.client.render;

import com.firstbober.larpcraft.mobs.entity.EndermanEntity;
import net.minecraft.block.Block;
import net.minecraft.client.render.block.BlockRenderManager;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.entity.LivingEntity;
import org.lwjgl.opengl.GL11;

/**
 * Draws the enderman: the mesh with its texture, the eyes unlit on top, and a carried block in front of
 * the body at arm height. Beta only has the item form of a block, so the carried one is its inventory cube.
 */
public class EndermanEntityRenderer extends LivingEntityRenderer {
    static final float SHADOW_RADIUS = 0.5F;
    static final String EYES = "/assets/larpcraft-mobs/stationapi/textures/entity/enderman/enderman_eyes.png";

    private final BlockRenderManager blocks = new BlockRenderManager();

    public EndermanEntityRenderer() {
        super(new EndermanEntityModel(), SHADOW_RADIUS);
        this.setDecorationModel(new EndermanEntityModel());
    }

    /** Both model passes need the synced state before they pose themselves. */
    @Override
    public void render(LivingEntity entity, double x, double y, double z, float yaw, float tickDelta) {
        EndermanEntity enderman = (EndermanEntity) entity;
        boolean creepy = enderman.isCreepy();
        boolean carrying = enderman.getCarriedBlock() != 0;
        EndermanEntityModel model = (EndermanEntityModel) this.model;
        EndermanEntityModel eyes = (EndermanEntityModel) this.decorationModel;
        model.creepy = eyes.creepy = creepy;
        model.carrying = eyes.carrying = carrying;
        super.render(enderman, x, y, z, yaw, tickDelta);
    }

    /** The eye pass: the eyes texture blended at full brightness whatever the light around. */
    @Override
    protected boolean bindTexture(LivingEntity entity, int layer, float tickDelta) {
        if (layer != 0) return false;
        this.bindTexture(EYES);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        return true;
    }

    /** Restores the entity's light after the unlit eyes, then draws the carried block in item form. */
    @Override
    protected void renderMore(LivingEntity entity, float tickDelta) {
        float brightness = entity.getBrightnessAtEyes(tickDelta);
        GL11.glColor3f(brightness, brightness, brightness);
        int carried = ((EndermanEntity) entity).getCarriedBlock();
        if (carried == 0) return;
        GL11.glPushMatrix();
        // Model units are pixels with y pointing down and the face towards -z: arm height, in front of the body.
        GL11.glTranslatef(0.0F, 8.0F, -14.0F);
        GL11.glScalef(8.0F, 8.0F, 8.0F);
        this.bindTexture("/terrain.png");
        this.blocks.render(Block.BLOCKS[carried], 0, brightness);
        GL11.glPopMatrix();
    }
}
