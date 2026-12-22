package com.orcasword;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.level.Level;
import net.minecraft.core.component.DataComponents;

public class OrcaBladeItem extends SwordItem {
    /** One growth step per swallowed food kind. */
    public static final int MAX_STEP = 30;
    /** Epic starts here: the charged fat-fish throw unlocks at this step. */
    public static final int EPIC_STEP = 21;

    /** 基础攻击力（下界合金剑 8），换盆门槛按「剑当前攻击力」算。 */
    public static final double BLADE_BASE_DAMAGE = 8.0D;
    /** 攻击力到 15 / 30 / 60 就喂不动当前等级的盆了。 */
    public static final double GATE_TIER1 = 15.0D;
    public static final double GATE_TIER2 = 30.0D;
    public static final double GATE_TIER3 = 60.0D;

    /** 不考虑饱食度、只看它「本来值多少」的攻击力，用来判定喂食盆等级。 */
    public static double attackValue(ItemStack stack) {
        int n = eaten(stack).size();
        return BLADE_BASE_DAMAGE
                + BENEFIT_RATIO * HALF * nutrition(stack) * (1.0D + ATTACK_PER_STEP * n) * DAMAGE_SCALE;
    }

    public static int requiredBasinTier(ItemStack stack) {
        double atk = attackValue(stack);
        if (atk >= GATE_TIER3) {
            return 3;
        }
        if (atk >= GATE_TIER2) {
            return 2;
        }
        if (atk >= GATE_TIER1) {
            return 1;
        }
        return 0;
    }

    public static String basinTierName(int tier) {
        switch (tier) {
            case 3:
                return "鲸落喂食盆";
            case 2:
                return "深渊喂食盆";
            case 1:
                return "海晶喂食盆";
            default:
                return "喂食盆";
        }
    }
    /** 0.3x of the food's own benefit, split half into damage and half into health. */
    public static final double BENEFIT_RATIO = 0.3D;
    public static final double HALF = 0.5D;
    /** Every swallowed kind adds +0.05% attack. */
    public static final double ATTACK_PER_STEP = 0.0005D;
    /** Global multiplier on the melee damage bonus. */
    public static final double DAMAGE_SCALE = 0.1D;
    /** Width grows faster than length, so growth is visible from the side too. */
    public static final double WIDTH_PER_STEP = 0.040D;
    public static final double LENGTH_PER_STEP = 0.025D;
    /** Charge = 1.5 s, minimum ~1 s of holding before it fires. */
    public static final int CHARGE_TICKS = 30;
    public static final int CHARGE_MIN = 20;

    public OrcaBladeItem(Item.Properties props) {
        super(Tiers.NETHERITE, props);
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return true;
    }

    public static List<String> eaten(ItemStack stack) {
        List<String> list = stack.get(OrcaSwordMod.EATEN.get());
        return list == null ? List.of() : list;
    }

    public static List<String> buffs(ItemStack stack) {
        List<String> list = stack.get(OrcaSwordMod.BUFFS.get());
        return list == null ? List.of() : list;
    }

    public static double nutrition(ItemStack stack) {
        Double d = stack.get(OrcaSwordMod.NUTRITION.get());
        return d == null ? 0.0D : d;
    }

    // ---------- 风味（涌现用） ----------

    public static final String F_FIRE = "fire";
    public static final String F_ICE = "ice";
    public static final String F_SWEET = "sweet";
    public static final String F_AQUA = "aqua";
    public static final String F_BITTER = "bitter";

    public static List<String> flavors(ItemStack stack) {
        List<String> list = stack.get(OrcaSwordMod.FLAVORS.get());
        return list == null ? List.of() : list;
    }

    public static int flavorCount(ItemStack stack, String tag) {
        int n = 0;
        for (String s : flavors(stack)) {
            if (s.equals(tag)) {
                n++;
            }
        }
        return n;
    }

    public static void addFlavor(ItemStack stack, String tag) {
        if (tag == null) {
            return;
        }
        List<String> merged = new ArrayList<>(flavors(stack));
        merged.add(tag);
        stack.set(OrcaSwordMod.FLAVORS.get(), merged);
    }

    public static String flavorName(String tag) {
        return switch (tag) {
            case F_FIRE -> "火";
            case F_ICE -> "冰";
            case F_SWEET -> "甜";
            case F_AQUA -> "水";
            case F_BITTER -> "苦";
            default -> tag;
        };
    }

    /** 从物品 id 和食物自带的药水效果里猜风味：先关键词，再看效果，最后按营养兜底。 */
    public static String flavorOf(ItemStack food) {
        String id = net.minecraft.core.registries.BuiltInRegistries.ITEM
                .getKey(food.getItem()).getPath();
        if (id.matches(".*(pepper|chili|chilli|spicy|curry|jalapeno|hot_sauce|paprika|ginger).*")) {
            return F_FIRE;
        }
        if (id.matches(".*(ice|freeze|frozen|cold|frost|snow|slush|chill).*")) {
            return F_ICE;
        }
        if (id.matches(".*(poison|rotten|spider_eye|puffer|nightshade|bitter|mold).*")) {
            return F_BITTER;
        }
        if (id.matches(".*(sugar|cake|cookie|honey|sweet|candy|chocolate|jam|pie|pudding|syrup).*")) {
            return F_SWEET;
        }
        if (id.matches(".*(fish|kelp|water|sea|squid|shell|clam|shrimp|crab|oyster|seaweed).*")) {
            return F_AQUA;
        }
        var fp = food.get(net.minecraft.core.component.DataComponents.FOOD);
        if (fp != null) {
            for (var possible : fp.effects()) {
                var eff = possible.effect().getEffect().value();
                var holder = possible.effect().getEffect();
                var key = holder.unwrapKey().map(k -> k.location().getPath()).orElse("");
                if (key.equals("fire_resistance") || key.equals("haste") || key.equals("speed")
                        || key.equals("strength")) {
                    return F_FIRE;
                }
                if (key.equals("slowness") || key.equals("movement_slowdown")) {
                    return F_ICE;
                }
                if (key.equals("poison") || key.equals("hunger") || key.equals("weakness")
                        || key.equals("nausea") || key.equals("confusion")) {
                    return F_BITTER;
                }
                if (key.equals("regeneration") || key.equals("saturation") || key.equals("health_boost")
                        || key.equals("absorption")) {
                    return F_SWEET;
                }
                if (eff.isBeneficial()) {
                    return F_SWEET;
                }
            }
            double nut = fp.nutrition();
            if (nut >= 6.0D) {
                return F_SWEET;
            }
            if (nut > 0.0D) {
                return F_AQUA;
            }
        }
        return null;
    }

    public static int stepOf(int eatenCount) {
        return Math.max(0, Math.min(MAX_STEP, eatenCount));
    }

    public static int stepOf(ItemStack stack) {
        return stepOf(eaten(stack).size());
    }

    public static double widthOf(int step) {
        return 1.0D + WIDTH_PER_STEP * step;
    }

    public static double lengthOf(int step) {
        return 1.0D + LENGTH_PER_STEP * step;
    }

    /** 饱食度满 → 全额；没满 → 减半（但不会像以前那样直接归零）。 */
    public static double satietyFactor(ItemStack stack) {
        return isFull(stack) ? 1.0D : 0.5D;
    }

    public static double damageBonus(ItemStack stack) {
        int n = eaten(stack).size();
        return BENEFIT_RATIO * HALF * nutrition(stack) * (1.0D + ATTACK_PER_STEP * n) * DAMAGE_SCALE
                * satietyFactor(stack);
    }

    public static final double HEALTH_SCALE = 0.2D;

    /** 生命上限是永久加到玩家身上的，这里返回已累积的总量（不随饱食度变化）。 */
    public static double healthBonus(ItemStack stack) {
        return BENEFIT_RATIO * HALF * nutrition(stack) * HEALTH_SCALE;
    }

    /** 未满时按一半结算的那份生命加成（弹幕伤害用）。 */
    public static double healthBonusLive(ItemStack stack) {
        return healthBonus(stack) * satietyFactor(stack);
    }

    // ---------- 饱食度 ----------

    /** 玩家饱食度上限是 20，剑是它的 10 倍。 */
    public static final int SATIETY_MAX = 200;
    /** 每 1 点营养价值换算成 5 点剑的饱食度。 */
    public static final int SATIETY_PER_NUTRITION = 5;
    /** 每砍中一刀消耗的饱食度。 */
    public static final int SATIETY_PER_HIT = 2;
    /** 每发虎鲸弹幕消耗的饱食度。 */
    public static final int SATIETY_PER_SHOT = 10;

    public static int satiety(ItemStack stack) {
        Integer v = stack.get(OrcaSwordMod.SATIETY.get());
        return v == null ? 0 : Math.max(0, Math.min(SATIETY_MAX, v));
    }

    public static void setSatiety(ItemStack stack, int value) {
        stack.set(OrcaSwordMod.SATIETY.get(), Math.max(0, Math.min(SATIETY_MAX, value)));
    }

    /** 返回真正变化的量（加满停在 200，扣空停在 0；amount 可为负）。 */
    public static int addSatiety(ItemStack stack, int amount) {
        int before = satiety(stack);
        int after = Math.max(0, Math.min(SATIETY_MAX, before + amount));
        setSatiety(stack, after);
        return after - before;
    }

    public static boolean isFull(ItemStack stack) {
        return satiety(stack) >= SATIETY_MAX;
    }

    public static float satietyRatio(ItemStack stack) {
        return satiety(stack) / (float) SATIETY_MAX;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.max(1, Math.round(13.0F * satietyRatio(stack)));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return isFull(stack) ? 0x35E0FF : 0x1B7FA8;
    }

    /** Rarity climbs with size: green -> blue -> purple. */
    public static Rarity rarityOf(int step) {
        if (step <= 0) {
            return Rarity.COMMON;
        }
        if (step <= 8) {
            return Rarity.UNCOMMON;
        }
        if (step <= 20) {
            return Rarity.RARE;
        }
        return Rarity.EPIC;
    }

    public static ChatFormatting colorOf(int step) {
        Rarity r = rarityOf(step);
        return switch (r) {
            case UNCOMMON -> ChatFormatting.GREEN;
            case RARE -> ChatFormatting.AQUA;
            case EPIC -> ChatFormatting.LIGHT_PURPLE;
            default -> ChatFormatting.WHITE;
        };
    }

    /** The name itself is recoloured, so rarity reads even where the tooltip is not drawn. */
    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable(this.getDescriptionId()).withStyle(colorOf(stepOf(stack)));
    }

    public static boolean canCharge(ItemStack stack) {
        return stepOf(stack) >= EPIC_STEP;
    }

    /** Projectile size grows with the blade: 1..10. */
    public static int fishSize(ItemStack stack) {
        return Math.max(1, Math.min(10, stepOf(stack) - EPIC_STEP + 1));
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.SPEAR;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return canCharge(stack) ? CHARGE_TICKS : 0;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!canCharge(stack) || player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.pass(stack);
        }
        player.startUsingItem(hand);
        if (!level.isClientSide) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.CONDUIT_ACTIVATE, SoundSource.PLAYERS, 0.8F, 1.4F);
        }
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int remaining) {
        if (!(entity instanceof Player player)) {
            return;
        }
        int used = getUseDuration(stack, entity) - remaining;
        if (used < CHARGE_MIN || !canCharge(stack)) {
            return;
        }
        if (level instanceof ServerLevel) {
            double attack = player.getAttributeValue(Attributes.ATTACK_DAMAGE);
            float dmg = (float) (attack + healthBonusLive(stack));
            FatFishProjectile fish = new FatFishProjectile(level, player, stack, dmg);
            fish.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 0.75F, 0.05F);
            level.addFreshEntity(fish);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.TRIDENT_THROW.value(), SoundSource.PLAYERS, 1.0F, 0.7F);
            addSatiety(stack, -SATIETY_PER_SHOT);
            player.containerMenu.broadcastChanges();
        }
        player.getCooldowns().addCooldown(this, 40);
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int count) {
        int used = getUseDuration(stack, entity) - count;
        if (level.isClientSide || used % 5 != 0) {
            return;
        }
        level.playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, SoundSource.PLAYERS, 0.6F, 1.6F);
        if (level instanceof ServerLevel server) {
        }
    }

    /**
     * @param foodId     registry id of the swallowed item
     * @param foodValue  the food's nutrition points (hunger restored)
     * @param newBuffs   "effectId|amplifier" strings collected from the food
     * @return true when this food kind was new and got swallowed
     */
    public static boolean applyGrowth(ItemStack stack, String foodId, double foodValue, List<String> newBuffs) {
        List<String> list = new ArrayList<>(eaten(stack));
        if (list.contains(foodId)) {
            return false;
        }
        list.add(foodId);
        stack.set(OrcaSwordMod.EATEN.get(), list);
        stack.set(OrcaSwordMod.NUTRITION.get(), nutrition(stack) + foodValue);

        if (!newBuffs.isEmpty()) {
            List<String> merged = new ArrayList<>(buffs(stack));
            for (String b : newBuffs) {
                if (!merged.contains(b)) {
                    merged.add(b);
                }
            }
            stack.set(OrcaSwordMod.BUFFS.get(), merged);
        }

        int step = stepOf(list.size());
        stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(step));
        stack.set(DataComponents.RARITY, rarityOf(step));
        return true;
    }

    public static boolean applyGrowth(ItemStack stack, String foodId, double foodValue) {
        return applyGrowth(stack, foodId, foodValue, List.of());
    }

    public static String buffName(String entry) {
        int bar = entry.indexOf('|');
        String id = bar < 0 ? entry : entry.substring(0, bar);
        int amp = bar < 0 ? 0 : parseIntSafe(entry.substring(bar + 1));
        var holder = net.minecraft.core.registries.BuiltInRegistries.MOB_EFFECT.getHolder(
                net.minecraft.resources.ResourceLocation.tryParse(id));
        String name = holder.map(h -> Component.translatable(h.value().getDescriptionId()).getString())
                .orElse(id);
        return amp <= 0 ? name : name + " " + roman(amp + 1);
    }

    private static int parseIntSafe(String s) {
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static String roman(int n) {
        return switch (n) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";
            default -> String.valueOf(n);
        };
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, ctx, lines, flag);
        int n = eaten(stack).size();
        int step = stepOf(n);
        Rarity r = rarityOf(step);
        ChatFormatting rc = colorOf(step);
        String rarityName = switch (r) {
            case UNCOMMON -> "精良";
            case RARE -> "稀有";
            case EPIC -> "史诗";
            default -> "普通";
        };
        lines.add(Component.literal("品质: " + rarityName).withStyle(rc));
        lines.add(Component.literal("吞噬种类: " + n + " / " + MAX_STEP).withStyle(ChatFormatting.GRAY));
        int needTier = requiredBasinTier(stack);
        String gateHint = needTier == 0 ? ""
                : String.format("（攻击力 %.1f 起）",
                needTier == 1 ? GATE_TIER1 : needTier == 2 ? GATE_TIER2 : GATE_TIER3);
        lines.add(Component.literal("喂食盆等级: " + basinTierName(needTier) + gateHint)
                .withStyle(needTier > 0 ? ChatFormatting.GOLD : ChatFormatting.DARK_GRAY));
        int sat = satiety(stack);
        int cells = Math.round(10.0F * satietyRatio(stack));
        String bar = "█".repeat(cells) + "░".repeat(Math.max(0, 10 - cells));
        lines.add(Component.literal("饱食度 " + bar + " " + sat + "/" + SATIETY_MAX)
                .withStyle(isFull(stack) ? ChatFormatting.AQUA : ChatFormatting.DARK_AQUA));
        lines.add(Component.literal("每刀 -" + SATIETY_PER_HIT + "，每发弹幕 -" + SATIETY_PER_SHOT
                + "；喂同一种食物可回满").withStyle(ChatFormatting.DARK_GRAY));
        if (!isFull(stack)) {
            lines.add(Component.literal("（饱食度没满：额外伤害按一半结算，附带效果暂停；生命上限已永久加过）")
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
        lines.add(Component.literal(String.format("额外伤害: +%.2f", damageBonus(stack))).withStyle(ChatFormatting.RED));
        lines.add(Component.literal(String.format("永久生命上限: +%.1f（吞下去就永久加，与是否手持无关）", healthBonus(stack))).withStyle(ChatFormatting.GOLD));
        lines.add(Component.literal(String.format("尺寸: 宽 %.0f%% / 长 %.0f%%",
                widthOf(step) * 100.0D, lengthOf(step) * 100.0D)).withStyle(ChatFormatting.DARK_AQUA));
        if (!buffs(stack).isEmpty()) {
            StringBuilder sb = new StringBuilder("附带效果: ");
            List<String> bs = buffs(stack);
            for (int i = 0; i < bs.size() && i < 6; i++) {
                if (i > 0) {
                    sb.append(", ");
                }
                sb.append(buffName(bs.get(i)));
            }
            if (bs.size() > 6) {
                sb.append(" 等 ").append(bs.size()).append(" 种");
            }
            lines.add(Component.literal(sb.toString()).withStyle(ChatFormatting.BLUE));
            lines.add(Component.literal("（只吃正面效果；负面效果变成喂食者 5 分钟反胃）")
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
        int fFire = flavorCount(stack, F_FIRE);
        int fIce = flavorCount(stack, F_ICE);
        int fSweet = flavorCount(stack, F_SWEET);
        int fAqua = flavorCount(stack, F_AQUA);
        int fBitter = flavorCount(stack, F_BITTER);
        if (fFire + fIce + fSweet + fAqua + fBitter > 0) {
            StringBuilder fs = new StringBuilder("风味: ");
            int[] vals = {fFire, fIce, fSweet, fAqua, fBitter};
            String[] tags = {F_FIRE, F_ICE, F_SWEET, F_AQUA, F_BITTER};
            boolean first = true;
            for (int i = 0; i < vals.length; i++) {
                if (vals[i] <= 0) {
                    continue;
                }
                if (!first) {
                    fs.append("  ");
                }
                fs.append(flavorName(tags[i])).append("×").append(vals[i]);
                first = false;
            }
            lines.add(Component.literal(fs.toString()).withStyle(ChatFormatting.GOLD));
            if (fFire >= 3) {
                lines.add(Component.literal("· 火：命中点燃对手").withStyle(ChatFormatting.DARK_GRAY));
            }
            if (fIce >= 3) {
                lines.add(Component.literal("· 冰：命中减速").withStyle(ChatFormatting.DARK_GRAY));
            }
            if (fSweet >= 3) {
                lines.add(Component.literal("· 甜：命中回一点血").withStyle(ChatFormatting.DARK_GRAY));
            }
            if (fBitter >= 3) {
                lines.add(Component.literal("· 苦：命中下毒").withStyle(ChatFormatting.DARK_GRAY));
            }
            if (fFire >= 3 && fIce >= 3) {
                lines.add(Component.literal("· 蒸汽：火冰相撞，命中溅出蒸汽").withStyle(ChatFormatting.WHITE));
            }
            if (fAqua >= 3 && fIce >= 3) {
                lines.add(Component.literal("· 霜潮：水波结冰，溅射范围更大").withStyle(ChatFormatting.AQUA));
            }
            if (fSweet >= 3 && fBitter >= 3) {
                lines.add(Component.literal("· 苦甜：代价回血，对手中毒").withStyle(ChatFormatting.LIGHT_PURPLE));
            }
            if (fFire >= 2 && fIce >= 2 && fSweet >= 2 && fAqua >= 2 && fBitter >= 2) {
                lines.add(Component.literal("· 五味调和：每隔一段时间一击炸开五味").withStyle(ChatFormatting.RED));
            }
        }
        if (canCharge(stack)) {
            lines.add(Component.literal("长按右键蓄力：大肥鱼冲撞（伤害随体积提升）")
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
        } else {
            lines.add(Component.literal("吞到第 " + EPIC_STEP + " 种（史诗）后可长按右键发射大肥鱼")
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
        if (n >= MAX_STEP) {
            lines.add(Component.literal("已长到极限").withStyle(ChatFormatting.DARK_GRAY));
        } else {
            lines.add(Component.literal("再吞 " + (MAX_STEP - n) + " 种可再长一圈").withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}