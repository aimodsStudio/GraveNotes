package com.aimodsstudio.gravenotes;

import net.minecraftforge.common.ForgeConfigSpec;

/** Server config: saved to {@code <world>/serverconfig/gravenotes-server.toml}. */
public final class GraveConfig {
    public static final ForgeConfigSpec SPEC;

    public static final ForgeConfigSpec.IntValue BEAM_SECONDS;
    public static final ForgeConfigSpec.IntValue MAX_RECORDS;
    public static final ForgeConfigSpec.BooleanValue ANNOUNCE_IN_CHAT;
    public static final ForgeConfigSpec.BooleanValue RECORD_ITEMS;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();

        BEAM_SECONDS = b
                .comment("How long the beam over the death spot stays visible, in seconds.")
                .defineInRange("beamSeconds", 60, 5, 600);

        MAX_RECORDS = b
                .comment("How many deaths are kept in each player's journal. Oldest entries are dropped first.")
                .defineInRange("maxRecordsPerPlayer", 100, 10, 1000);

        ANNOUNCE_IN_CHAT = b
                .comment("Print a clickable summary to the player's chat right after every death.")
                .define("announceInChat", true);

        RECORD_ITEMS = b
                .comment("Record the list of items the player had at the moment of death.")
                .define("recordItems", true);

        SPEC = b.build();
    }

    private GraveConfig() {
    }
}
