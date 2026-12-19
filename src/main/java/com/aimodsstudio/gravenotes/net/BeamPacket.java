package com.aimodsstudio.gravenotes.net;

import com.aimodsstudio.gravenotes.client.BeamRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Server to client: show a beam at {@code pos} in {@code dimension} for {@code ticks} ticks.
 * {@code ticks <= 0} removes all beams.
 */
public record BeamPacket(ResourceLocation dimension, BlockPos pos, int ticks) {

    public static BeamPacket clear() {
        return new BeamPacket(new ResourceLocation("minecraft", "overworld"), BlockPos.ZERO, 0);
    }

    public static void encode(BeamPacket p, FriendlyByteBuf buf) {
        buf.writeResourceLocation(p.dimension);
        buf.writeBlockPos(p.pos);
        buf.writeVarInt(p.ticks);
    }

    public static BeamPacket decode(FriendlyByteBuf buf) {
        return new BeamPacket(buf.readResourceLocation(), buf.readBlockPos(), buf.readVarInt());
    }

    public static void handle(BeamPacket p, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> BeamRenderer.handle(p)));
        ctx.get().setPacketHandled(true);
    }
}
