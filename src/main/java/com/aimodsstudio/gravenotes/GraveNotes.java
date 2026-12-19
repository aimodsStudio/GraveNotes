package com.aimodsstudio.gravenotes;

import com.aimodsstudio.gravenotes.net.ModNetwork;
import com.mojang.logging.LogUtils;
import net.minecraftforge.fml.IExtensionPoint;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.network.NetworkConstants;
import org.slf4j.Logger;

/**
 * GraveNotes: records every player death and lets the player light a temporary beam over the grave.
 * <p>
 * The mod works on a dedicated server alone (journal + chat + commands). Clients that also have
 * the mod installed additionally get the beam rendering.
 */
@Mod(GraveNotes.MOD_ID)
public class GraveNotes {
    public static final String MOD_ID = "gravenotes";
    public static final Logger LOGGER = LogUtils.getLogger();

    public GraveNotes() {
        ModLoadingContext context = ModLoadingContext.get();

        // Allow vanilla clients to join a server that has GraveNotes (and the other way round).
        context.registerExtensionPoint(IExtensionPoint.DisplayTest.class,
                () -> new IExtensionPoint.DisplayTest(() -> NetworkConstants.IGNORESERVERONLY, (remote, isServer) -> true));

        context.registerConfig(ModConfig.Type.SERVER, GraveConfig.SPEC);
        ModNetwork.register();
    }
}
