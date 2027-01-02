package com.thor.stormbreaker.registry;

import com.thor.stormbreaker.StormbreakerMod;
import com.thor.stormbreaker.block.BossAltarBlock;
import com.thor.stormbreaker.block.MjolnirRestBlock;
import com.thor.stormbreaker.item.GoatWhistleItem;
import com.thor.stormbreaker.item.InfinityGauntletItem;
import com.thor.stormbreaker.item.MjolnirItem;
import com.thor.stormbreaker.item.StormbreakerItem;
import com.thor.stormbreaker.item.TitanBeaconItem;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Unit;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;

import java.util.function.Function;

public final class ModItems {
    public static final Block URU_BLOCK = registerBlock("uru_block");

    public static final Block MJOLNIR_REST = registerMjolnirRest();

    public static final Item MJOLNIR_REST_ITEM = register("mjolnir_rest",
            properties -> new BlockItem(MJOLNIR_REST, properties),
            new Item.Properties().useBlockDescriptionPrefix().fireResistant().rarity(Rarity.EPIC));

    public static final Item TITAN_BEACON = register("titan_beacon",
            properties -> new TitanBeaconItem("thanos", properties),
            new Item.Properties().stacksTo(16).fireResistant().rarity(Rarity.EPIC));

    public static final Item HEL_CROWN = register("hel_crown",
            properties -> new TitanBeaconItem("hela", properties),
            new Item.Properties().stacksTo(16).fireResistant().rarity(Rarity.EPIC));

    public static final Item LOKI_CHARM = register("loki_charm",
            properties -> new TitanBeaconItem("loki", properties),
            new Item.Properties().stacksTo(16).fireResistant().rarity(Rarity.EPIC));

    public static final Item SURTUR_EMBER = register("surtur_ember",
            properties -> new TitanBeaconItem("surtur", properties),
            new Item.Properties().stacksTo(16).fireResistant().rarity(Rarity.EPIC));

    public static final Item INFINITY_GAUNTLET = register("infinity_gauntlet", InfinityGauntletItem::new,
            new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC));

    public static final Item GOAT_WHISTLE = register("goat_whistle", GoatWhistleItem::new,
            new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC));

    public static final Item THANOS_ALTAR = registerAltar("thanos");

    public static final Item HELA_ALTAR = registerAltar("hela");

    public static final Item LOKI_ALTAR = registerAltar("loki");

    public static final Item SURTUR_ALTAR = registerAltar("surtur");

    public static final Item URU = register("uru", Item::new,
            new Item.Properties().fireResistant().rarity(Rarity.RARE));

    public static final Item URU_BLOCK_ITEM = register("uru_block",
            properties -> new BlockItem(URU_BLOCK, properties),
            new Item.Properties().useBlockDescriptionPrefix().fireResistant().rarity(Rarity.RARE));

    public static final Item URU_AXE = register("uru_axe",
            properties -> new AxeItem(ToolMaterial.NETHERITE, 5.0F, -3.0F, properties),
            new Item.Properties().fireResistant().rarity(Rarity.RARE));

    public static final Item STORMBREAKER = register("stormbreaker",
            properties -> new StormbreakerItem(ToolMaterial.NETHERITE, 10.0F, -2.6F, properties),
            new Item.Properties()
                    .component(DataComponents.UNBREAKABLE, Unit.INSTANCE)
                    .fireResistant()
                    .rarity(Rarity.EPIC));

    public static final Item MJOLNIR = register("mjolnir", MjolnirItem::new,
            new Item.Properties()
                    .pickaxe(ToolMaterial.NETHERITE, 9.0F, -2.4F)
                    .component(DataComponents.UNBREAKABLE, Unit.INSTANCE)
                    .fireResistant()
                    .rarity(Rarity.EPIC));

    public static final Item THOR_HELMET = registerArmor("thor_helmet", ArmorType.HELMET);
    public static final Item THOR_CHESTPLATE = registerArmor("thor_chestplate", ArmorType.CHESTPLATE);
    public static final Item THOR_LEGGINGS = registerArmor("thor_leggings", ArmorType.LEGGINGS);
    public static final Item THOR_BOOTS = registerArmor("thor_boots", ArmorType.BOOTS);

    private ModItems() {
    }

    private static Item register(String name, Function<Item.Properties, Item> factory, Item.Properties properties) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, StormbreakerMod.id(name));
        Item item = factory.apply(properties.setId(key));
        return Registry.register(BuiltInRegistries.ITEM, key, item);
    }

    private static Item registerArmor(String name, ArmorType type) {
        return register(name, Item::new, new Item.Properties()
                .humanoidArmor(ModArmorMaterials.THOR, type)
                .fireResistant()
                .rarity(Rarity.EPIC));
    }

    private static Block registerBlock(String name) {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, StormbreakerMod.id(name));
        Block block = new Block(BlockBehaviour.Properties.of()
                .setId(key)
                .strength(30.0F, 1200.0F)
                .requiresCorrectToolForDrops()
                .sound(SoundType.NETHERITE_BLOCK)
                .lightLevel(state -> 7));
        return Registry.register(BuiltInRegistries.BLOCK, key, block);
    }

    private static Block registerMjolnirRest() {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, StormbreakerMod.id("mjolnir_rest"));
        Block block = new MjolnirRestBlock(BlockBehaviour.Properties.of()
                .setId(key)
                .strength(-1.0F, 3600000.0F)
                .sound(SoundType.METAL)
                .noOcclusion());
        return Registry.register(BuiltInRegistries.BLOCK, key, block);
    }

    private static Item registerAltar(String boss) {
        String name = boss + "_altar";
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, StormbreakerMod.id(name));
        Block block = Registry.register(BuiltInRegistries.BLOCK, key, new BossAltarBlock(boss,
                BlockBehaviour.Properties.of().setId(key).strength(50.0F, 3600000.0F)
                        .sound(SoundType.NETHERITE_BLOCK).lightLevel(state -> 12)));
        return register(name, properties -> new BlockItem(block, properties),
                new Item.Properties().useBlockDescriptionPrefix().fireResistant().rarity(Rarity.EPIC));
    }

    public static void register() {
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.COMBAT).register(entries -> {
            entries.accept(STORMBREAKER);
            entries.accept(MJOLNIR);
            entries.accept(URU_AXE);
            entries.accept(TITAN_BEACON);
            entries.accept(HEL_CROWN);
            entries.accept(LOKI_CHARM);
            entries.accept(SURTUR_EMBER);
            entries.accept(INFINITY_GAUNTLET);
            entries.accept(GOAT_WHISTLE);
            entries.accept(THANOS_ALTAR);
            entries.accept(HELA_ALTAR);
            entries.accept(LOKI_ALTAR);
            entries.accept(SURTUR_ALTAR);
            entries.accept(MJOLNIR_REST_ITEM);
            entries.accept(THOR_HELMET);
            entries.accept(THOR_CHESTPLATE);
            entries.accept(THOR_LEGGINGS);
            entries.accept(THOR_BOOTS);
        });
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.INGREDIENTS).register(entries -> {
            entries.accept(URU);
            entries.accept(URU_BLOCK_ITEM);
        });
    }
}
