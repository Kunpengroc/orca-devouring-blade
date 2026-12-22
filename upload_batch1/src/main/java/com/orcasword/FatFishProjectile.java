package com.orcasword;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** The epic-tier charged throw: a very fat fish that body-slams whatever is in front of you. */
public class FatFishProjectile extends ThrowableItemProjectile {
    public static final double RANGE = 25.0D;

    private float damage;
    private Vec3 origin;
    private boolean spent;

    public FatFishProjectile(EntityType<? extends FatFishProjectile> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
    }

    public FatFishProjectile(Level level, LivingEntity owner, ItemStack blade, float damage) {
        super(OrcaSwordMod.FAT_FISH_ENTITY.get(), owner, level);
        this.setNoGravity(true);
        this.damage = damage;
        ItemStack fish = new ItemStack(OrcaSwordMod.FAT_FISH.get());
        fish.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(OrcaBladeItem.fishSize(blade)));
        this.setItem(fish);
    }

    @Override
    protected Item getDefaultItem() {
        return OrcaSwordMod.FAT_FISH.get();
    }

    @Override
    public void tick() {
        super.tick();
        if (this.origin == null) {
            this.origin = this.position();
        }
        if (this.level().isClientSide) {
            return;
        }
        if (this.spent) {
            return;
        }
        if (this.origin.distanceTo(this.position()) > RANGE || this.tickCount > 120) {
            burst(false);
            return;
        }
        if (this.level() instanceof ServerLevel server) {
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        Entity target = result.getEntity();
        if (this.spent || this.level().isClientSide) {
            return;
        }
        if (this.getOwner() instanceof LivingEntity owner && target == owner) {
            return;
        }
        if (target instanceof LivingEntity living) {
            living.hurt(this.damageSources().thrown(this, this.getOwner()), this.damage);
        }
        if (this.level() instanceof ServerLevel server) {
            Vec3 p = target.position();
            server.playSound(null, target.blockPosition(), SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 1.0F, 0.7F);
        }
        burst(true);
    }

    @Override
    protected void onHitBlock(net.minecraft.world.phys.BlockHitResult result) {
        super.onHitBlock(result);
        burst(false);
    }

    private void burst(boolean loud) {
        if (this.spent) {
            return;
        }
        this.spent = true;
        if (this.level() instanceof ServerLevel server) {
            if (!loud) {
                server.playSound(null, this.blockPosition(), SoundEvents.BUBBLE_COLUMN_BUBBLE_POP,
                        SoundSource.PLAYERS, 0.7F, 1.0F);
            }
        }
        this.discard();
    }

    @Override
    public void playerTouch(Player player) {
        // fish is not a pickup
    }
}