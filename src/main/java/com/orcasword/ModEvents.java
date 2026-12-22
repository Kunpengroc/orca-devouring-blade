package com.orcasword;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

public class ModEvents {
    public static final ResourceLocation HEALTH_MOD = ResourceLocation.fromNamespaceAndPath(
            OrcaSwordMod.MODID, "blade_health");

    @SubscribeEvent
    public static void onToss(ItemTossEvent event) {
        ItemEntity entity = event.getEntity();
        if (entity.level().isClientSide) {
            return;
        }
        ItemStack stack = entity.getItem();
        if (!stack.is(OrcaSwordMod.ORCA_BLADE.get())) {
            return;
        }
        Level level = entity.level();
        BlockPos found = findBasin(level, entity.blockPosition(), 24);
        if (found == null) {
            if (event.getPlayer() instanceof ServerPlayer sp) {
                boolean anyBasin = hasBasin(level, entity.blockPosition(), 24);
                sp.displayClientMessage(net.minecraft.network.chat.Component.literal(
                        anyBasin ? "喂食盆里没有食物" : "24 格内没有喂食盆，剑只是被丢出去了"), false);
            }
            return;
        }
        event.setCanceled(true);
        ItemStack blade = stack.copy();
        entity.discard();
        ThrownOrcaBlade flying = new ThrownOrcaBlade(level, event.getPlayer(), blade);
        flying.setPos(event.getPlayer().getX(), event.getPlayer().getY() + 1.2D, event.getPlayer().getZ());
        flying.setTarget(found);
        level.addFreshEntity(flying);
        level.playSound(null, event.getPlayer().blockPosition(),
                net.minecraft.sounds.SoundEvents.TRIDENT_THROW.value(), net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.3F);
    }

    public static boolean hasBasin(Level level, BlockPos center, int radius) {
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -6, -radius), center.offset(radius, 6, radius))) {
            if (level.getBlockState(pos).getBlock() instanceof FeedingBasinBlock) {
                return true;
            }
        }
        return false;
    }

    public static BlockPos findBasin(Level level, BlockPos center, int radius) {
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -6, -radius), center.offset(radius, 6, radius))) {
            if (!(level.getBlockState(pos).getBlock() instanceof FeedingBasinBlock)) {
                continue;
            }
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof FeedingBasinBlockEntity basin && !basin.getFood().isEmpty()) {
                double d = center.distSqr(pos);
                if (d < bestDist) {
                    bestDist = d;
                    best = pos.immutable();
                }
            }
        }
        return best;
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) {
            return;
        }
        ItemStack main = player.getMainHandItem();
        if (!main.is(OrcaSwordMod.ORCA_BLADE.get())) {
            return;
        }
        double bonus = OrcaBladeItem.damageBonus(main);
        // 每砍一刀掉一点饱食度；掉光了食物增益就停，需要再喂
        OrcaBladeItem.addSatiety(main, -OrcaBladeItem.SATIETY_PER_HIT);
        // 把剑上的饱食度变化同步给客户端，否则耐久条要等背包刷新才变
        player.containerMenu.broadcastChanges();
        if (bonus > 0.0D) {
            // 三段连击：每次命中推进一段，第三段伤害更高
            long now = player.level().getGameTime();
            var data = player.getPersistentData();
            long last = data.getLong("orca_last_hit");
            int combo = (now - last <= 40) ? (data.getInt("orca_combo") + 1) % 3 : 0;
            data.putLong("orca_last_hit", now);
            data.putInt("orca_combo", combo);
            double mult = switch (combo) {
                case 1 -> 1.10D;
                case 2 -> 1.35D;
                default -> 1.0D;
            };
            event.setAmount((float) (event.getAmount() + bonus * mult));
            if (player.level() instanceof ServerLevel sl) {
                var look = player.getLookAngle();
                double reach = combo == 2 ? 2.4D : 1.8D;
                double cx = player.getX() + look.x * reach;
                double cy = player.getY() + 1.1D + look.y * 0.6D;
                double cz = player.getZ() + look.z * reach;
                sl.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.TRIDENT_RIPTIDE_1.value(), SoundSource.PLAYERS, 0.5F,
                        0.9F + 0.25F * combo);
            }
            applyFlavors(player, event, main);
        }
    }

    /** 风味之间的相互作用：一条规则各自生效，撞一起就冒出别的东西。 */
    private static void applyFlavors(ServerPlayer player, LivingIncomingDamageEvent event, ItemStack main) {
        if (!(event.getEntity() instanceof net.minecraft.world.entity.LivingEntity target)) {
            return;
        }
        int fire = OrcaBladeItem.flavorCount(main, OrcaBladeItem.F_FIRE);
        int ice = OrcaBladeItem.flavorCount(main, OrcaBladeItem.F_ICE);
        int sweet = OrcaBladeItem.flavorCount(main, OrcaBladeItem.F_SWEET);
        int aqua = OrcaBladeItem.flavorCount(main, OrcaBladeItem.F_AQUA);
        int bitter = OrcaBladeItem.flavorCount(main, OrcaBladeItem.F_BITTER);
        if (fire + ice + sweet + aqua + bitter == 0 || !(player.level() instanceof ServerLevel sl)) {
            return;
        }
        double cx = target.getX();
        double cy = target.getY() + target.getBbHeight() * 0.6D;
        double cz = target.getZ();

        if (fire >= 3) {
            target.setRemainingFireTicks(Math.max(target.getRemainingFireTicks(), 60));
        }
        if (ice >= 3) {
            target.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                    net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 40, 0), player);
        }
        if (sweet >= 3) {
            player.heal(1.0F);
        }
        if (bitter >= 3) {
            target.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                    net.minecraft.world.effect.MobEffects.POISON, 100, 0), player);
        }

        // —— 风味相撞 ——
        if (fire >= 3 && ice >= 3) {
            sl.playSound(null, cx, cy, cz, SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.8F, 1.3F);
            event.setAmount(event.getAmount() * 1.15F);
        }
        if (aqua >= 3 && ice >= 3) {
            sl.playSound(null, cx, cy, cz, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.6F, 1.6F);
        }
        if (sweet >= 3 && bitter >= 3) {
            player.hurt(player.damageSources().magic(), 1.0F);   // 苦甜：代价
        }

        // —— 五味调和：五样都攒够 2 份，每 15 秒炸一次 ——
        if (fire >= 2 && ice >= 2 && sweet >= 2 && aqua >= 2 && bitter >= 2) {
            var data = player.getPersistentData();
            long now = player.level().getGameTime();
            if (now - data.getLong("orca_five_last") > 300) {
                data.putLong("orca_five_last", now);
                for (var other : sl.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class,
                        target.getBoundingBox().inflate(4.0D), e -> e != player && e != target)) {
                    other.hurt(player.damageSources().magic(), 4.0F);
                    other.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                            net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 60, 0), player);
                }
                player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                        "五味调和：五股味道一起炸开了"), true);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        AttributeInstance attr = player.getAttribute(Attributes.MAX_HEALTH);
        if (attr == null) {
            return;
        }
        ItemStack main = player.getMainHandItem();
        if (main.is(OrcaSwordMod.ORCA_BLADE.get())) {
            migrateSatiety(player, main);
        }
        // 生命上限是「永久」的：存在玩家身上，不看手里拿什么
        double want = storedHealthBonus(player);
        AttributeModifier existing = attr.getModifier(HEALTH_MOD);
        if (existing != null && Math.abs(existing.amount() - want) > 1.0E-4D) {
            attr.removeModifier(HEALTH_MOD);
            existing = null;
        }
        if (existing == null && want > 0.0D) {
            attr.addTransientModifier(new AttributeModifier(HEALTH_MOD, want,
                    AttributeModifier.Operation.ADD_VALUE));
        }
        applyBuffs(player, main);
    }

    /** 死亡重生时把永久生命上限带过去。 */
    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        if (event.getOriginal().getPersistentData().contains(HP_TAG)) {
            event.getEntity().getPersistentData().putDouble(HP_TAG,
                    storedHealthBonus(event.getOriginal()));
        }
    }

    /** 玩家身上永久保存的「额外生命上限」，吞食物时累加。 */
    public static final String HP_TAG = "orcasword:bonus_hp";

    public static double storedHealthBonus(Player player) {
        return player.getPersistentData().getDouble(HP_TAG);
    }

    public static void addStoredHealth(Player player, double delta) {
        if (delta <= 0.0D) {
            return;
        }
        player.getPersistentData().putDouble(HP_TAG, storedHealthBonus(player) + delta);
    }

    /** 老存档里的剑没有饱食度数据：给它补满一次，免得老玩家一进来增益全没。 */
    private static void migrateSatiety(ServerPlayer player, ItemStack main) {
        if (main.get(OrcaSwordMod.SATIETY.get()) != null) {
            return;
        }
        boolean old = !OrcaBladeItem.eaten(main).isEmpty();
        OrcaBladeItem.setSatiety(main, old ? OrcaBladeItem.SATIETY_MAX : 0);
        if (old) {
            player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                    "虎鲸之刃长了胃：饱食度已补满，继续吃同种食物就能维持增益"), true);
        }
    }

    /** Rider effects taken from swallowed foods stay on the player while the blade is held. */
    private static void applyBuffs(ServerPlayer player, ItemStack main) {
        if (!main.is(OrcaSwordMod.ORCA_BLADE.get())) {
            return;
        }
        if (!OrcaBladeItem.isFull(main)) {
            return;   // 饱食度不满 → 附带效果也一起失效
        }
        for (String entry : OrcaBladeItem.buffs(main)) {
            int bar = entry.indexOf('|');
            String id = bar < 0 ? entry : entry.substring(0, bar);
            int amp = 0;
            if (bar >= 0) {
                try {
                    amp = Integer.parseInt(entry.substring(bar + 1).trim());
                } catch (NumberFormatException ignored) {
                    amp = 0;
                }
            }
            ResourceLocation rl = ResourceLocation.tryParse(id);
            if (rl == null) {
                continue;
            }
            var holder = net.minecraft.core.registries.BuiltInRegistries.MOB_EFFECT.getHolder(rl).orElse(null);
            if (holder == null) {
                continue;
            }
            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                    holder, 260, amp, false, false, true));
        }
    }
}