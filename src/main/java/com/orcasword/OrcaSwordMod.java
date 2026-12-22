package com.orcasword;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(OrcaSwordMod.MODID)
public class OrcaSwordMod {
    public static final String MODID = "orcasword";

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MODID);
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.ENTITY_TYPE, MODID);
    public static final DeferredRegister<DataComponentType<?>> COMPONENTS =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, MODID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<List<String>>> EATEN =
            COMPONENTS.register("eaten", () -> DataComponentType.<List<String>>builder()
                    .persistent(Codec.STRING.listOf())
                    .networkSynchronized(ByteBufCodecs.collection(ArrayList::new, ByteBufCodecs.STRING_UTF8))
                    .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Double>> NUTRITION =
            COMPONENTS.register("nutrition", () -> DataComponentType.<Double>builder()
                    .persistent(Codec.DOUBLE)
                    .networkSynchronized(ByteBufCodecs.DOUBLE)
                    .build());

    /** Rider effects inherited from swallowed foods, encoded as "effectId|amplifier". */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<List<String>>> BUFFS =
            COMPONENTS.register("buffs", () -> DataComponentType.<List<String>>builder()
                    .persistent(Codec.STRING.listOf())
                    .networkSynchronized(ByteBufCodecs.collection(ArrayList::new, ByteBufCodecs.STRING_UTF8))
                    .build());

    /** 剑自身的饱食度（0..200，等于玩家饱食度上限的 10 倍）。满了才有食物增益。 */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> SATIETY =
            COMPONENTS.register("satiety", () -> DataComponentType.<Integer>builder()
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT)
                    .build());

    /** 吞进来的「风味」标签，一个食物一条，重复即叠加（火/冰/甜/水/苦）。 */
    /** AY: pouch store (satiety points held by the nutrition pouch). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> POUCH_STORE =
            COMPONENTS.register("pouch_store", () -> DataComponentType.<Integer>builder()
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT)
                    .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<List<String>>> FLAVORS =
            COMPONENTS.register("flavors", () -> DataComponentType.<List<String>>builder()
                    .persistent(Codec.STRING.listOf())
                    .networkSynchronized(ByteBufCodecs.collection(ArrayList::new, ByteBufCodecs.STRING_UTF8))
                    .build());

    public static final DeferredItem<OrcaBladeItem> ORCA_BLADE = ITEMS.registerItem(
            "orca_blade",
            OrcaBladeItem::new,
            new Item.Properties().stacksTo(1).fireResistant());

    public static final DeferredItem<Item> FAT_FISH = ITEMS.registerSimpleItem(
            "fat_fish", new Item.Properties());


    public static final DeferredItem<NutritionPouchItem> NUTRITION_POUCH = ITEMS.registerItem(
            "nutrition_pouch", NutritionPouchItem::new, new Item.Properties().stacksTo(1));

    public static final DeferredBlock<FeedingBasinBlock> FEEDING_BASIN = BLOCKS.register(
            "feeding_basin",
            () -> new FeedingBasinBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .strength(3.5F, 6.0F)
                    .sound(SoundType.STONE)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()));

    public static final DeferredItem<net.minecraft.world.item.BlockItem> FEEDING_BASIN_ITEM =
            ITEMS.registerSimpleBlockItem(FEEDING_BASIN);

    /** 二级喂食盆：吃 10 种之后必须换它。 */
    public static final DeferredBlock<FeedingBasinBlock> FEEDING_BASIN_2 = BLOCKS.register(
            "feeding_basin_2",
            () -> new FeedingBasinBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WARPED_HYPHAE)
                    .strength(4.5F, 8.0F)
                    .sound(SoundType.STONE)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()));

    public static final DeferredItem<net.minecraft.world.item.BlockItem> FEEDING_BASIN_2_ITEM =
            ITEMS.registerSimpleBlockItem(FEEDING_BASIN_2);

    /** 三级喂食盆：吃 20 种之后必须换它。 */
    public static final DeferredBlock<FeedingBasinBlock> FEEDING_BASIN_3 = BLOCKS.register(
            "feeding_basin_3",
            () -> new FeedingBasinBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK)
                    .strength(6.0F, 12.0F)
                    .sound(SoundType.STONE)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()));

    public static final DeferredItem<net.minecraft.world.item.BlockItem> FEEDING_BASIN_3_ITEM =
            ITEMS.registerSimpleBlockItem(FEEDING_BASIN_3);

    /** 四级喂食盆：攻击力 60 之后唯一喂得动的盆，本身不设上限。 */
    public static final DeferredBlock<FeedingBasinBlock> FEEDING_BASIN_4 = BLOCKS.register(
            "feeding_basin_4",
            () -> new FeedingBasinBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE)
                    .strength(8.0F, 1200.0F)
                    .sound(SoundType.STONE)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()));

    public static final DeferredItem<net.minecraft.world.item.BlockItem> FEEDING_BASIN_4_ITEM =
            ITEMS.registerSimpleBlockItem(FEEDING_BASIN_4);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FeedingBasinBlockEntity>> BASIN_BE =
            BLOCK_ENTITIES.register("feeding_basin", () -> BlockEntityType.Builder.of(
                    (pos, state) -> new FeedingBasinBlockEntity(pos, state),
                    FEEDING_BASIN.get(), FEEDING_BASIN_2.get(),
                    FEEDING_BASIN_3.get(), FEEDING_BASIN_4.get()).build(null));

    public static final DeferredHolder<EntityType<?>, EntityType<ThrownOrcaBlade>> ORCA_BLADE_ENTITY =
            ENTITIES.register("orca_blade", () -> EntityType.Builder.<ThrownOrcaBlade>of(
                            ThrownOrcaBlade::new, MobCategory.MISC)
                    .sized(0.6F, 0.6F)
                    .clientTrackingRange(6)
                    .updateInterval(2)
                    .build("orcasword:orca_blade"));

    public static final DeferredHolder<EntityType<?>, EntityType<FatFishProjectile>> FAT_FISH_ENTITY =
            ENTITIES.register("fat_fish", () -> EntityType.Builder.<FatFishProjectile>of(
                            FatFishProjectile::new, MobCategory.MISC)
                    .sized(0.7F, 0.7F)
                    .clientTrackingRange(8)
                    .updateInterval(2)
                    .build("orcasword:fat_fish"));

    public OrcaSwordMod(IEventBus modBus) {
        ITEMS.register(modBus);
        BLOCKS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        ENTITIES.register(modBus);
        COMPONENTS.register(modBus);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.register(ModEvents.class);
        modBus.addListener(this::addToTabs);
    }

    private void addToTabs(net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent event) {
        String path = event.getTabKey().location().getPath();
        if ("combat".equals(path)) {
            event.accept(ORCA_BLADE);
        } else if ("functional_blocks".equals(path)) {
            event.accept(FEEDING_BASIN_ITEM);
            event.accept(FEEDING_BASIN_2_ITEM);
            event.accept(FEEDING_BASIN_3_ITEM);
            event.accept(FEEDING_BASIN_4_ITEM);
            event.accept(NUTRITION_POUCH);
        }
    }
}
