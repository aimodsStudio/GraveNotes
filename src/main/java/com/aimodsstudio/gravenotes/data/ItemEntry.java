package com.aimodsstudio.gravenotes.data;

/** One stack of items that was in the inventory at the moment of death. Serialised by Gson. */
public class ItemEntry {
    /** Registry id, e.g. {@code minecraft:diamond_sword}. */
    public String id;
    public int count;
    /** Plain display name at the time of death (fallback when the item no longer exists). */
    public String name;
    /** One of: hotbar, inventory, armor, offhand. */
    public String slot;
    /** Stack NBT as SNBT, or {@code null} when the stack has no tag (or it is too large to store). */
    public String nbt;
}
