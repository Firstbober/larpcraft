package com.firstbober.larpcraft.mobs.item;

import com.firstbober.larpcraft.mobs.Sounds;
import com.firstbober.larpcraft.core.Abilities;
import com.firstbober.larpcraft.mobs.entity.EnderPearlEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * The ender pearl item: right-click throws a pearl at speed 1.5 with divergence 1.0 and consumes one, at
 * most once a second per player. Beta has no item cooldowns, so the last throw's tick is kept per player.
 */
public class EnderPearlItem extends Item {
    public static final int MAX_COUNT = 16;
    public static final int COOLDOWN_TICKS = 20;

    private final Map<PlayerEntity, Integer> lastThrow = new WeakHashMap<>();

    public EnderPearlItem(int id) {
        super(id);
        this.maxCount = MAX_COUNT;
    }

    @Override
    public ItemStack use(ItemStack stack, World world, PlayerEntity user) {
        Integer thrown = this.lastThrow.get(user);
        if (thrown != null && user.age - thrown < COOLDOWN_TICKS) return stack;
        this.lastThrow.put(user, user.age);
        world.playSound(user, Sounds.PEARL_THROW, 0.5F, 0.4F / (world.random.nextFloat() * 0.4F + 0.8F));
        if (!world.isRemote) {
            world.spawnEntity(new EnderPearlEntity(world, user));
        }
        if (!Abilities.get(user).instabuild()) stack.count--;
        return stack;
    }
}
