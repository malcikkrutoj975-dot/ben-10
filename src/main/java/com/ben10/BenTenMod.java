package com.ben10;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.CustomModelDataComponent;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;

public class BenTenMod implements ModInitializer {
    public static final String ID = "ben10";

    public static final Item OMNITRIX = new OmnitrixItem(new Item.Settings()
            .maxCount(1).fireproof().rarity(Rarity.EPIC)
            .component(DataComponentTypes.CUSTOM_MODEL_DATA, new CustomModelDataComponent(1)));

    public static final Block PEDESTAL = new PedestalBlock(AbstractBlock.Settings.create()
            .strength(3f).luminance(s -> 12).nonOpaque().sounds(BlockSoundGroup.METAL));

    @Override
    public void onInitialize() {
        Registry.register(Registries.ITEM, Identifier.of(ID, "omnitrix"), OMNITRIX);
        Registry.register(Registries.BLOCK, Identifier.of(ID, "omnitrix_pedestal"), PEDESTAL);
        Registry.register(Registries.ITEM, Identifier.of(ID, "omnitrix_pedestal"), new BlockItem(PEDESTAL, new Item.Settings()));
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(e -> e.add(OMNITRIX));
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.FUNCTIONAL).register(e -> e.add(PEDESTAL));
        Transformations.init();
    }
}
