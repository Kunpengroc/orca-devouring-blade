package com.orcasword;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class ThrownOrcaBlade extends ThrowableItemProjectile {
    /** 负面效果的代价：5 分钟反胃。 */
    private static final int NAUSEA_TICKS = 6000;
    private BlockPos target;
    private int life;

    public ThrownOrcaBlade(EntityType<? extends ThrownOrcaBlade> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
    }

    public ThrownOrcaBlade(Level level, LivingEntity owner, ItemStack stack) {
        super(OrcaSwordMod.ORCA_BLADE_ENTITY.get(), owner, level);
        this.setItem(stack);
        this.setNoGravity(true);
    }

    @Override
    protected Item getDefaultItem() {
        return OrcaSwordMod.ORCA_BLADE.get();
    }

    public void setTarget(BlockPos pos) {
        this.target = pos;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide || this.target == null) {
            return;
        }
        this.life++;
        Vec3 center = Vec3.atCenterOf(this.target).add(0.0D, 0.55D, 0.0D);
        Vec3 here = this.position();
        Vec3 delta = center.subtract(here);
        double dist = delta.length();
        if (dist > 0.001D) {
            Vec3 step = delta.normalize().scale(Math.min(0.7D, dist));
            this.setPos(here.x + step.x, here.y + step.y, here.z + step.z);
            this.setDeltaMovement(Vec3.ZERO);
        }
        if (this.level() instanceof ServerLevel server) {
        }
        if (dist < 1.2D || this.life > 200) {
            this.arrive();
        }
    }

    private void arrive() {
        ItemStack sword = this.getItem();
        String report = null;
        if (this.level() instanceof ServerLevel server
                && this.level().getBlockEntity(this.target) instanceof FeedingBasinBlockEntity basin) {
            ItemStack food = basin.getFood();
            int needTier = OrcaBladeItem.requiredBasinTier(sword);
            int haveTier = FeedingBasinBlock.tierOf(this.level().getBlockState(this.target));
            if (haveTier < needTier) {
                report = "这个喂食盆承受不住它的胃口，换" + OrcaBladeItem.basinTierName(needTier) + "再喂";
            } else if (food.isEmpty()) {
                report = "喂食盆是空的";
            } else {
                double value = 0.0D;
                List<String> newBuffs = new java.util.ArrayList<>();
                boolean hasHarmful = false;
                var fp = food.get(net.minecraft.core.component.DataComponents.FOOD);
                if (fp != null) {
                    value = fp.nutrition();
                    for (var possible : fp.effects()) {
                        if (this.random.nextFloat() > possible.probability()) {
                            continue;
                        }
                        var inst = possible.effect();
                        // 只记录正面效果；负面效果一律不记，改成喂食的人吃 5 分钟反胃
                        if (!inst.getEffect().value().isBeneficial()) {
                            hasHarmful = true;
                            continue;
                        }
                        String effId = inst.getEffect().unwrapKey()
                                .map(k -> k.location().toString())
                                .orElse(null);
                        if (effId != null) {
                            newBuffs.add(effId + "|" + inst.getAmplifier());
                        }
                    }
                }
                String id = net.minecraft.core.registries.BuiltInRegistries.ITEM
                        .getKey(food.getItem()).toString();
                boolean fresh = OrcaBladeItem.applyGrowth(sword, id, value, newBuffs);
                int perItem = (int) Math.round(value * OrcaBladeItem.SATIETY_PER_NUTRITION);
                if (fresh) {
                    // 新食物：只吃 1 个，顺便填一点饱食度
                    food.shrink(1);
                    basin.setFood(food.isEmpty() ? ItemStack.EMPTY : food);
                    int gained = OrcaBladeItem.addSatiety(sword, perItem);
                    server.playSound(null, this.target, SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 1.0F, 0.8F);
                    server.playSound(null, this.target, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.6F, 1.4F);
                    int n = OrcaBladeItem.eaten(sword).size();
                    int step = OrcaBladeItem.stepOf(n);
                    // 生命上限永久加到玩家身上（这一口吃进去多少，就永久多多少血）
                    double hpGain = OrcaBladeItem.BENEFIT_RATIO * OrcaBladeItem.HALF
                            * value * OrcaBladeItem.HEALTH_SCALE;
                    if (this.getOwner() instanceof net.minecraft.world.entity.player.Player ownerPlayer) {
                        ModEvents.addStoredHealth(ownerPlayer, hpGain);
                    }
                    String extra = newBuffs.isEmpty() ? "" : "，附带 " + OrcaBladeItem.buffName(newBuffs.get(0))
                            + (newBuffs.size() > 1 ? " 等 " + newBuffs.size() + " 种" : "");
                    String flavor = OrcaBladeItem.flavorOf(food);
                    OrcaBladeItem.addFlavor(sword, flavor);
                    if (flavor != null) {
                        int fc = OrcaBladeItem.flavorCount(sword, flavor);
                        extra = extra + "，尝出 " + OrcaBladeItem.flavorName(flavor) + "×" + fc;
                        if (fc == 3) {
                            extra = extra + "（" + OrcaBladeItem.flavorName(flavor) + "的味道成型了）";
                        }
                    }
                    if (hasHarmful) {
                        // 负面效果不进剑里：喂食的人吃 5 分钟反胃，时间一到只剩正面效果
                        if (this.getOwner() instanceof ServerPlayer sp) {
                            sp.addEffect(new MobEffectInstance(MobEffects.CONFUSION, NAUSEA_TICKS, 0,
                                    false, true, true), this);
                        }
                        extra = extra + "，负面效果换成 5 分钟反胃";
                    }
                    report = String.format("虎鲸之刃在%s吞下了 %s（第 %d 种，宽 %.0f%% / 长 %.0f%%，饱食 +%d %s%s）",
                            OrcaBladeItem.basinTierName(haveTier),
                            food.getHoverName().getString(), n,
                            OrcaBladeItem.widthOf(step) * 100.0D,
                            OrcaBladeItem.lengthOf(step) * 100.0D, gained,
                            OrcaBladeItem.satiety(sword) + "/" + OrcaBladeItem.SATIETY_MAX, extra);
                } else {
                    // 已经吞过的同一种食物：整堆吃掉，全部换成饱食度
                    int count = food.getCount();
                    String foodName = food.getHoverName().getString();
                    int gained = OrcaBladeItem.addSatiety(sword, perItem * count);
                    if (gained <= 0) {
                        // 饱食度满的时候别把食物白吞了：原样留在盆里，等消耗掉再来
                        report = "饱食度已经满了（" + OrcaBladeItem.SATIETY_MAX + "/"
                                + OrcaBladeItem.SATIETY_MAX + "），这堆 " + foodName
                                + " 先留在盆里。砍几刀（每刀 -" + OrcaBladeItem.SATIETY_PER_HIT
                                + "）或发一次弹幕（-" + OrcaBladeItem.SATIETY_PER_SHOT + "）再来喂";
                    } else {
                        basin.setFood(ItemStack.EMPTY);
                        server.playSound(null, this.target, SoundEvents.GENERIC_DRINK, SoundSource.PLAYERS, 0.9F, 1.2F);
                        report = String.format("%s 已经吞过了，吃掉 %d 个补饱食度 +%d（%d/%d）%s",
                                foodName, count, gained,
                                OrcaBladeItem.satiety(sword), OrcaBladeItem.SATIETY_MAX,
                                OrcaBladeItem.isFull(sword) ? "，增益已激活" : "");
                    }
                }
            }
        } else {
            report = "喂食盆不见了";
        }
        ItemStack out = sword.copy();
        this.setItem(ItemStack.EMPTY);
        if (this.getOwner() instanceof Player player) {
            if (!player.getInventory().add(out)) {
                player.drop(out, false);
            }
            player.containerMenu.broadcastChanges();
            if (report != null) {
                player.displayClientMessage(net.minecraft.network.chat.Component.literal(report), false);
            }
        } else {
            this.spawnAtLocation(out);
        }
        this.discard();
    }
}