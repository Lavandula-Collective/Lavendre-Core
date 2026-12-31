package com.lavandula.lavendrecore.toolslot;

import net.minecraft.item.AxeItem;
import net.minecraft.item.HoeItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.PickaxeItem;
import net.minecraft.item.ShovelItem;
import net.minecraft.item.SwordItem;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.registry.tag.TagKey;

public enum ToolType {
    PICKAXE("pickaxe", ItemTags.PICKAXES, PickaxeItem.class),
    AXE("axe", ItemTags.AXES, AxeItem.class),
    SHOVEL("shovel", ItemTags.SHOVELS, ShovelItem.class),
    SWORD("sword", ItemTags.SWORDS, SwordItem.class),
    HOE("hoe", ItemTags.HOES, HoeItem.class);

    private final String id;
    private final TagKey<Item> tag;
    private final Class<? extends Item> itemClass;

    ToolType(String id, TagKey<Item> tag, Class<? extends Item> itemClass) {
        this.id = id;
        this.tag = tag;
        this.itemClass = itemClass;
    }

    public String id() {
        return id;
    }

    public boolean accepts(ItemStack stack) {
        return forStack(stack) == this;
    }

    /**
     * Picks one stable home for items that carry more than one tool tag. Some modded
     * tools are tagged as multiple tool types; without this ordering, quick-move can
     * place a pickaxe into whichever matching slot happens to be empty first.
     */
    public static ToolType forStack(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        // A concrete vanilla tool class is more specific than a broad or overlapping tag.
        for (ToolType type : values()) {
            if (type.itemClass.isInstance(stack.getItem())) {
                return type;
            }
        }
        // For custom items that use multiple tool tags, enum order is the stable priority.
        for (ToolType type : values()) {
            if (stack.isIn(type.tag)) {
                return type;
            }
        }
        return null;
    }
}
