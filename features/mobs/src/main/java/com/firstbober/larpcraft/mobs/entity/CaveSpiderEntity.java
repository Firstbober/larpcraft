package com.firstbober.larpcraft.mobs.entity;

import com.firstbober.larpcraft.mobs.MobsFeature;
import com.firstbober.larpcraft.mobs.SilverfishRules;
import net.minecraft.entity.mob.SpiderEntity;
import net.minecraft.item.Item;
import net.minecraft.world.World;
import net.modificationstation.stationapi.api.server.entity.MobSpawnDataProvider;
import net.modificationstation.stationapi.api.util.Identifier;

/**
 * The cave spider of 26.4.1 on Beta's spider: 12 health in a 0.7 x 0.5 box, with climbing, leaping,
 * light-gated targeting and a uniform 0-2 string drop. Poison has no carrier in Beta and is
 * left out, and the spider's spawn extras never run because nothing spawns it naturally.
 */
public class CaveSpiderEntity extends SpiderEntity implements MobSpawnDataProvider {
    public static final String TEXTURE = "/assets/larpcraft-mobs/stationapi/textures/entity/cave_spider.png";

    public CaveSpiderEntity(World world) {
        super(world);
        this.texture = TEXTURE;
        this.setBoundingBoxSpacing(0.7F, 0.5F);
        this.health = 12;
    }

    @Override
    public float getEyeHeight() {
        return 0.45F;
    }

    @Override
    public Identifier getHandlerIdentifier() {
        return MobsFeature.CAVE_SPIDER;
    }

    /** The Beta spider drop is still a uniform 0-2 string count, represented by the pure shared rule. */
    @Override
    protected void dropItems() {
        int count = SilverfishRules.string(this.random);
        for (int i = 0; i < count; i++) this.dropItem(Item.STRING.id, 1);
    }
}
