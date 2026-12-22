package com.orcasword;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * 营养袋：把食物折算成储备，握在副手贴着虎鲸剑右键时抽出来补剑的饱食度。
 * 每一份营养 = SATIETY_PER_NUTRITION 点饱食度，和喂食盆的换算完全一致。
 */
public class NutritionPouchItem extends Item {

    /** 储备上限。 */
    public static final int STORE_MAX = 2000;
    /** 一次右键最多塞几个食物。 */
    public static final int PACK_PER_USE = 8;

    public NutritionPouchItem(Properties props) {
        super(props);
    }

    public static int store(ItemStack pouch) {
        Integer v = pouch.get(OrcaSwordMod.POUCH_STORE.get());
        if (v == null) {
            return 0;
        }
        return Math.max(0, Math.min(STORE_MAX, v));
    }

    public static void setStore(ItemStack pouch, int value) {
        pouch.set(OrcaSwordMod.POUCH_STORE.get(), Math.max(0, Math.min(STORE_MAX, value)));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack pouch = player.getItemInHand(hand);
        InteractionHand otherHand = hand == InteractionHand.MAIN_HAND
                ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        ItemStack off = player.getItemInHand(otherHand);

        if (off.is(OrcaSwordMod.ORCA_BLADE.get())) {
            return feedBlade(level, player, pouch, off);
        }
        return packFood(level, player, pouch);
    }

    /** 把储备灌进剑里。 */
    private InteractionResultHolder<ItemStack> feedBlade(Level level, Player player, ItemStack pouch, ItemStack blade) {
        if (level.isClientSide) {
            return InteractionResultHolder.sidedSuccess(pouch, true);
        }
        int need = OrcaBladeItem.SATIETY_MAX - OrcaBladeItem.satiety(blade);
        if (need <= 0) {
            player.displayClientMessage(Component.literal("剑的饱食度是满的（" + OrcaBladeItem.SATIETY_MAX
                    + "/" + OrcaBladeItem.SATIETY_MAX + "），先砍几刀再来").withStyle(ChatFormatting.GRAY), false);
            return InteractionResultHolder.success(pouch);
        }
        int have = store(pouch);
        if (have <= 0) {
            player.displayClientMessage(Component.literal("营养袋是空的，先把食物装进去")
                    .withStyle(ChatFormatting.GRAY), false);
            return InteractionResultHolder.success(pouch);
        }
        int take = Math.min(have, need);
        OrcaBladeItem.addSatiety(blade, take);
        setStore(pouch, have - take);
        level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_DRINK, SoundSource.PLAYERS, 0.7F, 1.3F);
        player.containerMenu.broadcastChanges();
        player.displayClientMessage(Component.literal("往剑里灌了 " + take + " 点饱食度（现在 "
                        + OrcaBladeItem.satiety(blade) + "/" + OrcaBladeItem.SATIETY_MAX + "），袋里还剩 " + store(pouch))
                .withStyle(ChatFormatting.AQUA), false);
        return InteractionResultHolder.success(pouch);
    }

    /** 把背包里的食物折成储备。 */
    private InteractionResultHolder<ItemStack> packFood(Level level, Player player, ItemStack pouch) {
        if (level.isClientSide) {
            return InteractionResultHolder.sidedSuccess(pouch, true);
        }
        int space = STORE_MAX - store(pouch);
        if (space <= 0) {
            player.displayClientMessage(Component.literal("营养袋已经装满了（" + STORE_MAX + "）")
                    .withStyle(ChatFormatting.GRAY), false);
            return InteractionResultHolder.success(pouch);
        }
        Inventory inv = player.getInventory();
        int packed = 0;
        int gained = 0;
        for (int i = 0; i < inv.getContainerSize() && packed < PACK_PER_USE && space > 0; i++) {
            ItemStack stack = inv.getItem(i);
            if (stack.isEmpty() || stack.is(this)) {
                continue;
            }
            FoodProperties food = stack.get(DataComponents.FOOD);
            if (food == null) {
                continue;
            }
            int per = Math.round(food.nutrition() * (float) OrcaBladeItem.SATIETY_PER_NUTRITION);
            if (per <= 0) {
                continue;
            }
            while (!stack.isEmpty() && packed < PACK_PER_USE && space > 0) {
                stack.shrink(1);
                packed++;
                gained += per;
                space -= per;
            }
        }
        if (packed <= 0) {
            player.displayClientMessage(Component.literal("背包里没有能装进去的食物")
                    .withStyle(ChatFormatting.GRAY), false);
            return InteractionResultHolder.success(pouch);
        }
        setStore(pouch, store(pouch) + gained);
        level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 0.7F, 1.2F);
        player.containerMenu.broadcastChanges();
        player.displayClientMessage(Component.literal("装进 " + packed + " 个食物，储备 +" + gained
                        + "（" + store(pouch) + "/" + STORE_MAX + "）")
                .withStyle(ChatFormatting.GOLD), false);
        return InteractionResultHolder.success(pouch);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return store(stack) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0F * store(stack) / (float) STORE_MAX);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0xE0B65A;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        int have = store(stack);
        lines.add(Component.literal(String.format("储备: %d / %d", have, STORE_MAX))
                .withStyle(have > 0 ? ChatFormatting.GOLD : ChatFormatting.DARK_GRAY));
        lines.add(Component.literal("副手拿虎鲸剑 · 右键 → 把储备灌进剑里").withStyle(ChatFormatting.AQUA));
        lines.add(Component.literal("其它情况右键 → 把背包里的食物折成储备（一次最多 "
                + PACK_PER_USE + " 个）").withStyle(ChatFormatting.GRAY));
        lines.add(Component.literal("每个食物按 营养值 × " + OrcaBladeItem.SATIETY_PER_NUTRITION
                + " 折算，和喂食盆一个算法").withStyle(ChatFormatting.DARK_GRAY));
    }
}
