package com.firstbober.larpcraft.mobs.client.render;

import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.util.math.MathHelper;

/**
 * The silverfish mesh: seven segments of growing and shrinking sections along the back, three fins over
 * the middle ones, laid out for the 64 x 32 texture. The segments wave with age, the outer ones most.
 */
public class SilverfishEntityModel extends EntityModel {
    private static final int[][] SIZES = {{3, 2, 2}, {4, 3, 2}, {6, 4, 3}, {3, 3, 3}, {2, 2, 3}, {2, 1, 2}, {1, 1, 2}};
    private static final int[][] TEXTURES = {{0, 0}, {0, 4}, {0, 9}, {0, 16}, {0, 22}, {11, 0}, {13, 4}};
    private static final float ROOT_Y = 24.0F;
    private static final float FIRST_SEGMENT_Z = -3.5F;

    private final ModelPart[] segments = new ModelPart[SIZES.length];
    private final ModelPart[] fins = new ModelPart[3];
    private final float[] segmentZ = new float[SIZES.length];

    public SilverfishEntityModel() {
        float placement = FIRST_SEGMENT_Z;
        for (int i = 0; i < SIZES.length; i++) {
            int[] size = SIZES[i];
            this.segments[i] = new ModelPart(TEXTURES[i][0], TEXTURES[i][1]);
            this.segments[i].addCuboid(-size[0] * 0.5F, 0.0F, -size[2] * 0.5F, size[0], size[1], size[2], 0.0F);
            this.segments[i].setPivot(0.0F, ROOT_Y - size[1], placement);
            this.segmentZ[i] = placement;
            if (i < SIZES.length - 1) placement += (size[2] + SIZES[i + 1][2]) * 0.5F;
        }
        this.fins[0] = this.fin(20, 0, -5.0F, 10, 8, SIZES[2][2], 16.0F, this.segmentZ[2]);
        this.fins[1] = this.fin(20, 11, -3.0F, 6, 4, SIZES[4][2], 20.0F, this.segmentZ[4]);
        this.fins[2] = this.fin(20, 18, -3.0F, 6, 5, SIZES[1][2], 19.0F, this.segmentZ[1]);
    }

    private static ModelPart fin(int u, int v, float x, int width, int height, int depth, float y, float z) {
        ModelPart fin = new ModelPart(u, v);
        fin.addCuboid(x, 0.0F, -depth * 0.5F, width, height, depth, 0.0F);
        fin.setPivot(0.0F, y, z);
        return fin;
    }

    @Override
    public void render(float limbAngle, float limbDistance, float animationProgress, float headYaw, float headPitch, float scale) {
        this.setAngles(limbAngle, limbDistance, animationProgress, headYaw, headPitch, scale);
        for (ModelPart segment : this.segments) segment.render(scale);
        for (ModelPart fin : this.fins) fin.render(scale);
    }

    @Override
    public void setAngles(float limbAngle, float limbDistance, float animationProgress, float headYaw, float headPitch, float scale) {
        for (int i = 0; i < this.segments.length; i++) {
            int distance = Math.abs(i - 2);
            float phase = animationProgress * 0.9F + i * 0.15F * (float) Math.PI;
            this.segments[i].yaw = MathHelper.cos(phase) * (float) Math.PI * 0.05F * (1 + distance);
            this.segments[i].pivotX = MathHelper.sin(phase) * (float) Math.PI * 0.2F * distance;
        }
        this.fins[0].yaw = this.segments[2].yaw;
        this.fins[1].yaw = this.segments[4].yaw;
        this.fins[1].pivotX = this.segments[4].pivotX;
        this.fins[2].yaw = this.segments[1].yaw;
        this.fins[2].pivotX = this.segments[1].pivotX;
    }
}
