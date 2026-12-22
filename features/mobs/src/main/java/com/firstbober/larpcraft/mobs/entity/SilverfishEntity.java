package com.firstbober.larpcraft.mobs.entity;

import com.firstbober.larpcraft.mobs.MobsFeature;
import com.firstbober.larpcraft.mobs.SilverfishRules;
import com.firstbober.larpcraft.mobs.Sounds;
import com.firstbober.larpcraft.mobs.block.InfestedBlock;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MonsterEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.modificationstation.stationapi.api.server.entity.MobSpawnDataProvider;
import net.modificationstation.stationapi.api.util.Identifier;

import java.util.List;

/**
 * The silverfish of 26.4.1 on Beta's {@link MonsterEntity}: 8 health in a 0.4 x 0.3 box, no drops. A hit
 * with an attacker wakes the infested blocks around it twenty ticks later and alerts its kind; an idle one
 * merges into a host block beside it.
 */
public class SilverfishEntity extends MonsterEntity implements MobSpawnDataProvider {
    public static final String TEXTURE = "/assets/larpcraft-mobs/stationapi/textures/entity/silverfish/silverfish.png";
    /** Beta's first step sounds after this much walk, scaled like its own accumulator. */
    private static final int FIRST_STEP = 1;

    private int lookForFriends;
    private float stepDistance;
    private int nextStep = FIRST_STEP;

    public SilverfishEntity(World world) {
        super(world);
        this.texture = TEXTURE;
        this.setBoundingBoxSpacing(0.4F, 0.3F);
        this.health = 8;
        this.movementSpeed = 0.7F;
        this.attackDamage = 1;
    }

    @Override
    public float getEyeHeight() {
        return 0.13F;
    }

    @Override
    public Identifier getHandlerIdentifier() {
        return MobsFeature.SILVERFISH;
    }

    /** The body turns with the head each tick. */
    @Override
    public void tick() {
        this.bodyYaw = this.yaw;
        super.tick();
        if (this.world.isRemote) return;
        this.tickWakeUp();
        this.tryMerge();
        this.tickStep();
    }

    /** Damage with a source arms the timer; a hit that landed also alerts every silverfish within 16 blocks. */
    @Override
    public boolean damage(Entity source, int amount) {
        if (source != null && this.lookForFriends == 0) this.lookForFriends = SilverfishRules.WAKE_DELAY;
        boolean hurt = super.damage(source, amount);
        if (hurt && source instanceof LivingEntity && source != this) this.alertOthers(source);
        return hurt;
    }

    private void alertOthers(Entity attacker) {
        List others = this.world.collectEntitiesByClass(SilverfishEntity.class,
            this.boundingBox.expand(SilverfishRules.ALERT_RANGE, SilverfishRules.ALERT_RANGE, SilverfishRules.ALERT_RANGE));
        for (Object entry : others) {
            SilverfishEntity other = (SilverfishEntity) entry;
            if (other != this && other.getTarget() != attacker
                && SilverfishRules.withinAlertRange(other.x - this.x, other.y - this.y, other.z - this.z)
                && other.canSee(attacker)) other.setTarget(attacker);
        }
    }

    /** Twenty ticks after a hit the box x, z +-10 / y +-5 is scanned; each infested block is destroyed with drops. */
    private void tickWakeUp() {
        if (this.lookForFriends <= 0 || --this.lookForFriends > 0) return;
        SilverfishRules.wakeUp(
            MathHelper.floor(this.x), MathHelper.floor(this.y), MathHelper.floor(this.z),
            (x, y, z) -> Block.BLOCKS[this.world.getBlockId(x, y, z)] instanceof InfestedBlock,
            this.random::nextBoolean,
            (x, y, z) -> {
                Block block = Block.BLOCKS[this.world.getBlockId(x, y, z)];
                block.dropStacks(this.world, x, y, z, this.world.getBlockMeta(x, y, z));
                this.world.setBlock(x, y, z, 0);
            });
    }

    /** Idle, without a path and once per ten checks, a host block one step away becomes its infested variant. */
    private void tryMerge() {
        if (this.target != null || this.hasPath() || this.random.nextInt(SilverfishRules.MERGE_CHANCE) != 0) return;
        int[] direction = SilverfishRules.mergeDirection(this.random);
        int x = MathHelper.floor(this.x) + direction[0];
        int y = MathHelper.floor(this.y + 0.5) + direction[1];
        int z = MathHelper.floor(this.z) + direction[2];
        InfestedBlock infested = InfestedBlock.infested(Block.BLOCKS[this.world.getBlockId(x, y, z)]);
        if (infested == null) return;
        this.world.setBlock(x, y, z, infested.id);
        this.animateSpawn();
        this.markDead();
    }

    /** Prefers walking on host blocks. */
    @Override
    protected float getPathfindingFavor(int x, int y, int z) {
        return InfestedBlock.isHost(Block.BLOCKS[this.world.getBlockId(x, y - 1, z)]) ? 10.0F : super.getPathfindingFavor(x, y, z);
    }

    /** Its own step sound replaces the block's, so Beta's accumulator stays off. */
    @Override
    protected boolean bypassesSteppingEffects() {
        return false;
    }

    private void tickStep() {
        this.stepDistance = SilverfishRules.stepDistance(this.stepDistance, this.x - this.prevX, this.z - this.prevZ);
        if (this.onGround && this.stepDistance > this.nextStep) {
            this.nextStep++;
            this.world.playSound(this, Sounds.SILVERFISH_STEP, 0.15F, 1.0F);
        }
    }

    @Override
    protected String getRandomSound() {
        return Sounds.SILVERFISH_SAY;
    }

    @Override
    protected String getHurtSound() {
        return Sounds.SILVERFISH_HURT;
    }

    @Override
    protected String getDeathSound() {
        return Sounds.SILVERFISH_DEATH;
    }
}
