package com.aimodsstudio.gravenotes.event;

import com.aimodsstudio.gravenotes.GraveConfig;
import com.aimodsstudio.gravenotes.GraveNotes;
import com.aimodsstudio.gravenotes.command.DeathsCommand;
import com.aimodsstudio.gravenotes.data.DeathLog;
import com.aimodsstudio.gravenotes.data.DeathRecord;
import com.aimodsstudio.gravenotes.text.DeathFormat;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The inventory is snapshotted at the earliest moment (before other mods can touch it) but only
 * written to the journal at the very end, and only if nobody cancelled the death.
 */
@Mod.EventBusSubscriber(modid = GraveNotes.MOD_ID)
public final class ServerEvents {
    private static final Map<UUID, DeathRecord> PENDING = new HashMap<>();

    private ServerEvents() {
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDeathSnapshot(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer) {
            return;
        }
        try {
            PENDING.put(player.getUUID(), DeathCapture.capture(player, event.getSource()));
        } catch (Exception e) {
            GraveNotes.LOGGER.error("GraveNotes: failed to capture death of {}", player.getGameProfile().getName(), e);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeathCommit(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer) {
            return;
        }
        DeathRecord record = PENDING.remove(player.getUUID());
        if (record == null || event.isCanceled()) {
            return;
        }
        try {
            DeathLog.add(player.server, player.getUUID(), player.getGameProfile().getName(), record);
            if (GraveConfig.ANNOUNCE_IN_CHAT.get()) {
                for (Component line : DeathFormat.announce(record)) {
                    player.sendSystemMessage(line);
                }
            }
        } catch (Exception e) {
            GraveNotes.LOGGER.error("GraveNotes: failed to save death of {}", player.getGameProfile().getName(), e);
        }
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        DeathsCommand.register(event.getDispatcher());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        PENDING.clear();
        DeathLog.clearCache();
    }
}
