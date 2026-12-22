package com.firstbober.larpcraft.mobs.entity;

import com.firstbober.larpcraft.mobs.MobsFeature;
import com.firstbober.larpcraft.mobs.Sounds;
import com.firstbober.larpcraft.mobs.mixin.EntityFallDistanceAccessor;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.thrown.SnowballEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.modificationstation.stationapi.api.entity.HasOwner;
import net.modificationstation.stationapi.api.server.entity.EntitySpawnDataProvider;
import net.modificationstation.stationapi.api.util.Identifier;

import java.util.List;

/**
 * A thrown ender pearl of 26.4.1, launched like Beta's snowball at speed 1.5 with divergence 1.0 and
 * tracked like one. On any hit it bursts into portal particles, moves its owner to where it was a tick
 * earlier without fall distance, and for a player adds 5 damage and the teleport sound.
 */
public class EnderPearlEntity extends SnowballEntity implements HasOwner, EntitySpawnDataProvider {
    static final float SPEED = 1.5F;
    static final float DIVERGENCE = 1.0F;
    static final int DAMAGE = 5;
    static final int PARTICLES = 32;
    /** The owner cannot be hit before this many ticks in the air. */
    private static final int OWNER_GRACE = 5;
    private static final double HIT_MARGIN = 0.3;

    /** How a dedicated server moves a player; set by {@code PearlDedicated}, absent on a client. */
    @FunctionalInterface
    public interface PlayerTeleport {
        void teleport(PlayerEntity player, double x, double y, double z);
    }

    public static PlayerTeleport dedicatedTeleport;

    private LivingEntity owner;
    /** The position at the end of the previous tick: where the owner lands. */
    private double lastTickPearlX;
    private double lastTickPearlY;
    private double lastTickPearlZ;
    private int airTime;

    public EnderPearlEntity(World world) {
        super(world);
    }

    /** Appears at the owner's eye, a tenth of a block lower, and flies along its look. */
    public EnderPearlEntity(World world, LivingEntity owner) {
        super(world);
        this.owner = owner;
        this.setPositionAndAnglesKeepPrevAngles(owner.x, owner.y + owner.getEyeHeight() - 0.1, owner.z, owner.yaw, owner.pitch);
        Vec3d look = owner.getLookVector();
        this.setVelocity(look.x, look.y, look.z, SPEED, DIVERGENCE);
    }

    @Override
    public Identifier getHandlerIdentifier() {
        return MobsFeature.ENDER_PEARL;
    }

    @Override
    public LivingEntity getOwner() {
        return this.owner;
    }

    @Override
    public void setOwner(Entity entity) {
        this.owner = entity instanceof LivingEntity living ? living : null;
    }

    @Override
    public void tick() {
        this.lastTickPearlX = this.x;
        this.lastTickPearlY = this.y;
        this.lastTickPearlZ = this.z;
        this.baseTick();
        if (this.dead) return;
        this.airTime++;
        Vec3d from = Vec3d.createCached(this.x, this.y, this.z);
        Vec3d to = Vec3d.createCached(this.x + this.velocityX, this.y + this.velocityY, this.z + this.velocityZ);
        HitResult hit = this.world.raycast(from, to);
        if (hit != null) {
            to = Vec3d.createCached(hit.pos.x, hit.pos.y, hit.pos.z);
        } else if (!this.world.isRemote) {
            Entity entity = this.findHitEntity(from, to);
            if (entity != null) hit = new HitResult(entity);
        }
        if (hit != null) {
            this.onHit(hit);
            return;
        }
        this.move();
    }

    /** The first collidable entity on this tick's segment, ignoring the owner while it is new. */
    private Entity findHitEntity(Vec3d from, Vec3d to) {
        Entity nearest = null;
        double nearestDistance = 0.0;
        List entities = this.world.getEntities(this,
            this.boundingBox.stretch(this.velocityX, this.velocityY, this.velocityZ).expand(1.0, 1.0, 1.0));
        for (Object entry : entities) {
            Entity entity = (Entity) entry;
            if (!entity.isCollidable() || (entity == this.owner && this.airTime < OWNER_GRACE)) continue;
            HitResult hit = entity.boundingBox.expand(HIT_MARGIN, HIT_MARGIN, HIT_MARGIN).raycast(from, to);
            if (hit != null) {
                double distance = from.distanceTo(hit.pos);
                if (nearest == null || distance < nearestDistance) {
                    nearest = entity;
                    nearestDistance = distance;
                }
            }
        }
        return nearest;
    }

    protected void onHit(HitResult hit) {
        if (hit.entity != null) hit.entity.damage(this.owner, 0);
        for (int i = 0; i < PARTICLES; i++) {
            this.world.addParticle("portal", this.x, this.y + this.random.nextDouble() * 2.0, this.z,
                this.random.nextGaussian(), 0.0, this.random.nextGaussian());
        }
        if (!this.world.isRemote) this.teleportOwner();
        this.markDead();
    }

    private void teleportOwner() {
        LivingEntity owner = this.owner;
        if (owner == null || !owner.isAlive() || owner.isSleeping()) return;
        double x = this.lastTickPearlX;
        double y = this.lastTickPearlY;
        double z = this.lastTickPearlZ;
        if (owner instanceof PlayerEntity && dedicatedTeleport != null) {
            dedicatedTeleport.teleport((PlayerEntity) owner, x, y, z);
        } else {
            owner.setPositionAndAngles(x, y, z, owner.yaw, owner.pitch);
            owner.velocityX = 0.0;
            owner.velocityY = 0.0;
            owner.velocityZ = 0.0;
        }
        ((EntityFallDistanceAccessor) owner).larpcraft$setFallDistance(0.0F);
        if (owner instanceof PlayerEntity player) player.damage(null, DAMAGE);
        this.world.playSound(x, y, z, Sounds.TELEPORT, 1.0F, 1.0F);
    }

    /** Snowball flight: light drag, gravity, and the facing smoothed along the path. */
    private void move() {
        this.x += this.velocityX;
        this.y += this.velocityY;
        this.z += this.velocityZ;
        float horizontal = MathHelper.sqrt(this.velocityX * this.velocityX + this.velocityZ * this.velocityZ);
        this.yaw = (float) (Math.atan2(this.velocityX, this.velocityZ) * 180.0 / Math.PI);
        this.pitch = (float) (Math.atan2(this.velocityY, horizontal) * 180.0 / Math.PI);
        while (this.pitch - this.prevPitch < -180.0F) this.prevPitch -= 360.0F;
        while (this.pitch - this.prevPitch >= 180.0F) this.prevPitch += 360.0F;
        while (this.yaw - this.prevYaw < -180.0F) this.prevYaw -= 360.0F;
        while (this.yaw - this.prevYaw >= 180.0F) this.prevYaw += 360.0F;
        this.pitch = this.prevPitch + (this.pitch - this.prevPitch) * 0.2F;
        this.yaw = this.prevYaw + (this.yaw - this.prevYaw) * 0.2F;
        float drag = this.isSubmergedInWater() ? 0.8F : 0.99F;
        this.velocityX *= drag;
        this.velocityY *= drag;
        this.velocityZ *= drag;
        this.velocityY -= 0.03F;
        this.setPosition(this.x, this.y, this.z);
    }

    /** A pearl never rests in the ground: nothing of the snowball's ground state is saved. */
    @Override
    public void writeNbt(NbtCompound nbt) {
    }

    @Override
    public void readNbt(NbtCompound nbt) {
    }

    @Override
    public void onPlayerInteraction(PlayerEntity player) {
    }
}
