package com.aimodsstudio.gravenotes.data;

import java.util.ArrayList;
import java.util.List;

/** A single entry of the death journal. Serialised by Gson, so keep fields public and simple. */
public class DeathRecord {
    /** Per-player sequence number, shown as #id in chat. */
    public int id;
    /** Unix time in milliseconds. */
    public long time;
    /** Dimension id, e.g. {@code minecraft:overworld}. */
    public String dimension;
    public int x;
    public int y;
    public int z;
    /** Death message as plain text (server language). */
    public String causeText;
    /** Death message as JSON text component, so the client can show it in its own language. */
    public String causeJson;
    /** True when keepInventory was active, so nothing was dropped. */
    public boolean keepInventory;
    /** True when the player died below the world (the void) - dropped items are destroyed. */
    public boolean voidDeath;
    public List<ItemEntry> items = new ArrayList<>();
}
