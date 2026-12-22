package com.firstbober.larpcraft.mobs.entity;

import com.firstbober.larpcraft.mobs.MobsFeature;
import com.firstbober.larpcraft.mobs.EndermanRules;
import com.firstbober.larpcraft.mobs.SilverfishRules;
import com.firstbober.larpcraft.mobs.Sounds;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.entity.mob.MonsterEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.FireballEntity;
import net.minecraft.entity.projectile.thrown.EggEntity;
import net.minecraft.entity.projectile.thrown.SnowballEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.modificationstation.stationapi.api.server.entity.MobSpawnDataProvider;
import net.modificationstation.stationapi.api.util.Identifier;

import java.util.List;

/**
 * The enderman of 26.4.1 on Beta's {@link MonsterEntity}: neutral until stared at or hurt, teleports away
 * from projectiles and from damage without a living attacker, carries a block, and takes damage in water.
 *
 * <p>Beta has no attributes: health is {@code health}, speed is {@code movementSpeed} (0.8 calm, 1.2 angry)
 * and the attack is the inherited 20-tick melee of {@code attackDamage} 7.
 */
public class EndermanEntity extends MonsterEntity implements MobSpawnDataProvider {
    public static final String TEXTURE = "/assets/larpcraft-mobs/stationapi/textures/entity/enderman/enderman.png";
    public static final float EYE_HEIGHT = 2.55F;
    static final float CALM_SPEED = 0.8F;
    static final float ANGRY_SPEED = 1.2F;
    /** Tracker keys: bit 0 creepy and bit 1 stared at in one byte, the carried block id in one int. */
    static final int FLAGS = 20;
    static final int CARRIED = 21;
    static final byte CREEPY = 1;
    static final byte STARED_AT = 2;
    private static final double STARE_RANGE = 64.0;
    private static final int TAKE_CHANCE = 20;
    private static final int PLACE_CHANCE = 2000;
    private static final int STARE_SOUND_INTERVAL = 400;
    /** A projectile delivering a hit is in flight this close to the enderman it hit. */
    private static final double PROJECTILE_REACH = 6.0;

    /** Tick at which the current anger ends; the tick the target last changed, for the daylight calm. */
    private int angerEndsAt;
    private int targetChangeTime;
    private int lastStareSound = Integer.MIN_VALUE;
    private int aggroTime;
    private int teleportTime;
    private PlayerEntity pendingTarget;

    public EndermanEntity(World world) {
        super(world);
        this.texture = TEXTURE;
        this.setBoundingBoxSpacing(0.6F, 2.9F);
        this.health = 40;
        this.movementSpeed = CALM_SPEED;
        this.attackDamage = 7;
        this.stepHeight = 1.0F;
    }

    @Override
    protected void initDataTracker() {
        this.getDataTracker().startTracking(FLAGS, (byte) 0);
        this.getDataTracker().startTracking(CARRIED, 0);
    }

    @Override
    public float getEyeHeight() {
        return EYE_HEIGHT;
    }

    @Override
    public Identifier getHandlerIdentifier() {
        return MobsFeature.ENDERMAN;
    }

    public boolean isCreepy() {
        return (this.getDataTracker().getByte(FLAGS) & CREEPY) != 0;
    }

    public boolean hasBeenStaredAt() {
        return (this.getDataTracker().getByte(FLAGS) & STARED_AT) != 0;
    }

    private void setFlag(byte flag, boolean on) {
        byte flags = this.getDataTracker().getByte(FLAGS);
        this.getDataTracker().set(FLAGS, on ? (byte) (flags | flag) : (byte) (flags & ~flag));
    }

    /** The carried block's id, 0 when empty-handed. */
    public int getCarriedBlock() {
        return this.getDataTracker().getInt(CARRIED);
    }

    public void setCarriedBlock(int blockId) {
        this.getDataTracker().set(CARRIED, blockId);
    }

    /** The tick the current anger ends. */
    public int angerEndTick() {
        return this.angerEndsAt;
    }

    /** Neutral: proximity alone never picks a target; a stare or a hurt does. */
    @Override
    protected Entity getTargetInRange() {
        return null;
    }

    /** A new target turns the enderman creepy and fast for a fresh 20-39 seconds; none calms it. */
    @Override
    public void setTarget(Entity target) {
        super.setTarget(target);
        this.pendingTarget = null;
        if (target == null) {
            this.targetChangeTime = 0;
            this.setFlag(CREEPY, false);
            this.setFlag(STARED_AT, false);
            this.movementSpeed = CALM_SPEED;
        } else {
            this.targetChangeTime = this.age;
            this.angerEndsAt = this.age + EndermanRules.angerTicks(this.random);
            this.setFlag(CREEPY, true);
            this.movementSpeed = ANGRY_SPEED;
        }
    }

    /** A dead target calms it; while its target stares from within 16 blocks it only looks back. */
    @Override
    protected void tickLiving() {
        if (this.world.isRemote) {
            super.tickLiving();
            return;
        }
        if (this.target != null && !this.target.isAlive()) this.setTarget(null);
        if (this.target instanceof PlayerEntity player
            && this.getSquaredDistance(player) <= EndermanRules.FREEZE_DISTANCE_SQ && this.isBeingStaredBy(player)) {
            this.setPath(null);
            this.sidewaysSpeed = 0.0F;
            this.forwardSpeed = 0.0F;
            this.jumping = false;
            this.lookAt(player, 30.0F, 30.0F);
            return;
        }
        super.tickLiving();
    }

    @Override
    public void tick() {
        super.tick();
        if (this.world.isRemote) return;
        if (this.isAlive() && this.isWet()) this.damage(null, 1);
        if (this.target != null && this.age >= this.angerEndsAt) this.setTarget(null);
        this.updateStare();
        this.updateCarriedBlock();
        this.tryDaylightCalm();
    }

    /** The look-for-player goal: five ticks of a stare, then the stare keeps the enderman still or moves it away. */
    private void updateStare() {
        if (this.pendingTarget != null) {
            PlayerEntity player = this.pendingTarget;
            boolean staring = player.isAlive() && this.getSquaredDistance(player) <= STARE_RANGE * STARE_RANGE && this.isBeingStaredBy(player);
            if (!staring) {
                this.pendingTarget = null;
            } else if (--this.aggroTime <= 0) {
                this.setTarget(player);
                this.playStareSound();
            }
            return;
        }
        if (this.target == null) {
            PlayerEntity player = this.world.getClosestPlayer(this, STARE_RANGE);
            if (player != null && player.isAlive() && this.isBeingStaredBy(player)) {
                this.pendingTarget = player;
                this.aggroTime = EndermanRules.AGGRO_DELAY;
                this.teleportTime = 0;
                this.setFlag(STARED_AT, true);
            }
            return;
        }
        if (!(this.target instanceof PlayerEntity player)) return;
        double distanceSq = this.getSquaredDistance(player);
        if (this.isBeingStaredBy(player)) {
            if (distanceSq < EndermanRules.FLEE_DISTANCE_SQ) this.teleport();
            this.teleportTime = 0;
        } else if (distanceSq > EndermanRules.FREEZE_DISTANCE_SQ && this.teleportTime++ >= EndermanRules.TELEPORT_DELAY
            && this.teleportTowards(player)) {
            this.teleportTime = 0;
        }
    }

    /** About once per 20 ticks empty-handed it takes a block; about once per 2000 ticks carrying it places one. */
    private void updateCarriedBlock() {
        if (this.getCarriedBlock() == 0) {
            if (this.random.nextInt(TAKE_CHANCE) == 0) this.takeCarriedBlock();
        } else if (this.random.nextInt(PLACE_CHANCE) == 0) {
            this.placeCarriedBlock();
        }
    }

    /** In daylight, 600 ticks after the target last changed, a bright sky-lit enderman calms and teleports. */
    private void tryDaylightCalm() {
        if (this.world.ambientDarkness >= 4 || this.age < this.targetChangeTime + EndermanRules.DEAGGRESSION_TIME) return;
        int x = MathHelper.floor(this.x);
        int y = MathHelper.floor(this.y);
        int z = MathHelper.floor(this.z);
        float brightness = this.world.getLightLevel(x, y, z) / 15.0F;
        if (brightness > 0.5F && this.world.isTopY(x, y, z) && this.random.nextFloat() * 30.0F < (brightness - 0.4F) * 2.0F) {
            this.setTarget(null);
            this.teleport();
        }
    }

    /** A stare that turns the enderman creepy sounds at most every 400 ticks, at volume 2.5. */
    private void playStareSound() {
        if (this.age >= this.lastStareSound + STARE_SOUND_INTERVAL) {
            this.lastStareSound = this.age;
            this.world.playSound(this, Sounds.ENDERMAN_STARE, 2.5F, 1.0F);
        }
    }

    /**
     * Projectiles never hurt it: the enderman teleports up to 64 times instead. Any other damage lands, and
     * damage without a living attacker is followed by a random teleport nine times in ten.
     */
    @Override
    public boolean damage(Entity source, int amount) {
        if (this.world.isRemote) return false;
        if (this.isProjectileHit(source)) {
            for (int i = 0; i < EndermanRules.TELEPORT_TRIES && !this.teleport(); i++) {
                // Keep trying: each attempt draws a fresh landing.
            }
            return false;
        }
        boolean hurt = super.damage(source, amount);
        if (!(source instanceof LivingEntity) && this.random.nextInt(10) != 0) this.teleport();
        if (hurt && this.target != null) this.setTarget(this.target);
        return hurt;
    }

    /**
     * Beta's projectiles pass their shooter as the damage source, so a hit is recognised by a projectile of
     * the shooter being in flight within reach at the moment of the hit. Thrown items keep their owner
     * private and deal no damage of their own, so any of them in flight counts.
     */
    private boolean isProjectileHit(Entity source) {
        if (!(source instanceof LivingEntity)) return false;
        List nearby = this.world.getEntities(this, this.boundingBox.expand(PROJECTILE_REACH, PROJECTILE_REACH, PROJECTILE_REACH));
        for (Object entry : nearby) {
            Entity entity = (Entity) entry;
            if (entity.dead) continue;
            if (entity instanceof ArrowEntity arrow) {
                if (arrow.owner == source) return true;
            } else if (entity instanceof FireballEntity fireball) {
                if (fireball.owner == source) return true;
            } else if (entity instanceof SnowballEntity || entity instanceof EggEntity) {
                return true;
            }
        }
        return false;
    }

    /** Death drops 0-1 ender pearls and the carried block as itself. */
    @Override
    protected void dropItems() {
        int pearls = SilverfishRules.pearls(this.random);
        for (int i = 0; i < pearls; i++) this.dropItem(MobsFeature.enderPearl.id, 1);
        int carried = this.getCarriedBlock();
        if (carried != 0) this.dropItem(carried, 1);
    }

    @Override
    protected String getRandomSound() {
        return this.isCreepy() ? Sounds.ENDERMAN_SCREAM : Sounds.ENDERMAN_IDLE;
    }

    @Override
    protected String getHurtSound() {
        return Sounds.ENDERMAN_HURT;
    }

    @Override
    protected String getDeathSound() {
        return Sounds.ENDERMAN_DEATH;
    }

    @Override
    public void writeNbt(NbtCompound nbt) {
        super.writeNbt(nbt);
        nbt.putInt("carriedBlock", this.getCarriedBlock());
        nbt.putInt("AngerTime", Math.max(0, this.angerEndsAt - this.age));
    }

    @Override
    public void readNbt(NbtCompound nbt) {
        super.readNbt(nbt);
        this.setCarriedBlock(nbt.getInt("carriedBlock"));
        this.angerEndsAt = this.age + nbt.getInt("AngerTime");
    }

    /** The player's view direction meets the eyes within the stare cone with a clear line of sight. */
    public boolean isBeingStaredBy(PlayerEntity player) {
        if (player == null || !player.isAlive()) return false;
        Vec3d look = player.getLookVector();
        double eyeY = player.y + player.getEyeHeight();
        double dx = this.x - player.x;
        double dy = this.y + EYE_HEIGHT - eyeY;
        double dz = this.z - player.z;
        if (!EndermanRules.inStareCone(look.x, look.y, look.z, dx, dy, dz)) return false;
        return this.world.raycast(Vec3d.createCached(player.x, eyeY, player.z), Vec3d.createCached(this.x, this.y + EYE_HEIGHT, this.z)) == null;
    }

    /** x and z within 32 blocks, y within -32..31, resolved by the landing test; sounds at both ends. */
    public boolean teleport() {
        if (this.world.isRemote || !this.isAlive()) return false;
        return this.teleport(
            this.x + EndermanRules.randomHorizontalOffset(this.random),
            this.y + EndermanRules.randomVerticalOffset(this.random),
            this.z + EndermanRules.randomHorizontalOffset(this.random));
    }

    public boolean teleport(double x, double y, double z) {
        if (this.world.isRemote || !this.isAlive()) return false;
        if (!EndermanRules.canLand(this::blockAt, this::boxIsFree, x, y, z, this.width, this.height)) return false;
        double oldX = this.x;
        double oldY = this.y;
        double oldZ = this.z;
        this.setPositionAndAngles(x, y, z, this.yaw, this.pitch);
        this.setPath(null);
        this.world.playSound(oldX, oldY, oldZ, Sounds.TELEPORT, 1.0F, 1.0F);
        this.world.playSound(this, Sounds.TELEPORT, 1.0F, 1.0F);
        return true;
    }

    private int blockAt(int x, int y, int z) {
        return this.world.getBlockId(x, y, z);
    }

    /** No colliding block, no entity and no liquid in the box. */
    private boolean boxIsFree(Box box) {
        return this.world.getEntityCollisions(this, box).isEmpty()
            && !this.world.isMaterialInBox(box, Material.WATER)
            && !this.world.isMaterialInBox(box, Material.LAVA);
    }

    /** 16 blocks towards the target with a jitter of +-8, and y within -8..7. */
    private boolean teleportTowards(Entity target) {
        double dx = this.x - target.x;
        double dy = this.y + this.height * 0.5 - (target.y + target.getEyeHeight());
        double dz = this.z - target.z;
        double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (length == 0.0) return false;
        dx /= length;
        dy /= length;
        dz /= length;
        return this.teleport(
            this.x + (this.random.nextDouble() - 0.5) * 8.0 - dx * 16.0,
            this.y + (this.random.nextInt(16) - 8) - dy * 16.0,
            this.z + (this.random.nextDouble() - 0.5) * 8.0 - dz * 16.0);
    }

    /** Takes a holdable block within x, z +-2 and y 0..3 that its eye line reaches, leaving no drop. */
    private void takeCarriedBlock() {
        int x = MathHelper.floor(this.x - 2.0 + this.random.nextDouble() * 4.0);
        int y = MathHelper.floor(this.y + this.random.nextDouble() * 3.0);
        int z = MathHelper.floor(this.z - 2.0 + this.random.nextDouble() * 4.0);
        Block block = Block.BLOCKS[this.world.getBlockId(x, y, z)];
        if (!Holdable.isHoldable(block)) return;
        HitResult hit = this.world.raycast(
            Vec3d.createCached(MathHelper.floor(this.x) + 0.5, y + 0.5, MathHelper.floor(this.z) + 0.5),
            Vec3d.createCached(x + 0.5, y + 0.5, z + 0.5));
        if (hit != null && (hit.blockX != x || hit.blockY != y || hit.blockZ != z)) return;
        this.world.setBlock(x, y, z, 0);
        this.setCarriedBlock(block.id);
    }

    /**
     * Places the carried block at x, z +-1 and y 0..2 onto air above a full block that is not bedrock,
     * where it survives and nothing stands.
     */
    public boolean placeCarriedBlock() {
        int carried = this.getCarriedBlock();
        if (carried == 0) return false;
        int x = MathHelper.floor(this.x - 1.0 + this.random.nextDouble() * 2.0);
        int y = MathHelper.floor(this.y + this.random.nextDouble() * 2.0);
        int z = MathHelper.floor(this.z - 1.0 + this.random.nextDouble() * 2.0);
        if (!this.world.isAir(x, y, z)) return false;
        Block below = Block.BLOCKS[this.world.getBlockId(x, y - 1, z)];
        if (below == null || below == Block.BEDROCK || !below.isFullCube()) return false;
        Block block = Block.BLOCKS[carried];
        if (!block.canPlaceAt(this.world, x, y, z)) return false;
        if (!this.world.getEntities(this, Box.create(x, y, z, x + 1.0, y + 1.0, z + 1.0)).isEmpty()) return false;
        this.world.setBlock(x, y, z, carried);
        block.onPlaced(this.world, x, y, z);
        this.setCarriedBlock(0);
        return true;
    }
}
