package com.aimodsstudio.gravenotes.net;

import com.aimodsstudio.gravenotes.GraveNotes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class ModNetwork {
    private static final String PROTOCOL = "1";

    /** Both sides accept a missing channel, so vanilla clients can join and clients without the mod can join. */
    public static final SimpleChannel CHANNEL = NetworkRegistry.ChannelBuilder
            .named(new ResourceLocation(GraveNotes.MOD_ID, "main"))
            .networkProtocolVersion(() -> PROTOCOL)
            .clientAcceptedVersions(NetworkRegistry.acceptMissingOr(PROTOCOL))
            .serverAcceptedVersions(NetworkRegistry.acceptMissingOr(PROTOCOL))
            .simpleChannel();

    private ModNetwork() {
    }

    public static void register() {
        CHANNEL.registerMessage(0, BeamPacket.class, BeamPacket::encode, BeamPacket::decode,
                BeamPacket::handle, java.util.Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    /** True when the player's client has GraveNotes installed and can draw the beam. */
    public static boolean canShowBeam(ServerPlayer player) {
        return CHANNEL.isRemotePresent(player.connection.connection);
    }

    public static void send(ServerPlayer player, BeamPacket packet) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }
}
