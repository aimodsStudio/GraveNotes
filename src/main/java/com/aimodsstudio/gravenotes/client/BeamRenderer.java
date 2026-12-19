package com.aimodsstudio.gravenotes.client;

import com.aimodsstudio.gravenotes.GraveNotes;
import com.aimodsstudio.gravenotes.net.BeamPacket;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/**
 * Client side: keeps the list of active beams and draws each one like a vanilla beacon beam,
 * from the bottom of the world to the build limit. Beams expire by themselves.
 */
@Mod.EventBusSubscriber(modid = GraveNotes.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class BeamRenderer {
    private static final int MAX_BEAMS = 8;
    private static final float[] COLOR = {1.0F, 0.15F, 0.15F};

    private record Beam(ResourceLocation dimension, BlockPos pos, long expiresAt) {
    }

    private static final List<Beam> BEAMS = new ArrayList<>();

    private BeamRenderer() {
    }

    /** Called from the network handler on the client thread. */
    public static void handle(BeamPacket packet) {
        if (packet.ticks() <= 0) {
            BEAMS.clear();
            return;
        }
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        BEAMS.removeIf(b -> b.dimension().equals(packet.dimension()) && b.pos().equals(packet.pos()));
        while (BEAMS.size() >= MAX_BEAMS) {
            BEAMS.remove(0);
        }
        BEAMS.add(new Beam(packet.dimension(), packet.pos(), level.getGameTime() + packet.ticks()));
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        BEAMS.clear();
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRIPWIRE_BLOCKS || BEAMS.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) {
            return;
        }

        long gameTime = level.getGameTime();
        BEAMS.removeIf(b -> gameTime >= b.expiresAt());

        ResourceLocation current = level.dimension().location();
        Vec3 cam = event.getCamera().getPosition();
        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        boolean drew = false;

        for (Beam beam : BEAMS) {
            if (!beam.dimension().equals(current)) {
                continue;
            }
            BlockPos p = beam.pos();
            poseStack.pushPose();
            poseStack.translate(p.getX() - cam.x, p.getY() - cam.y, p.getZ() - cam.z);
            int yOffset = level.getMinBuildHeight() - p.getY();
            BeaconRenderer.renderBeaconBeam(poseStack, buffers, BeaconRenderer.BEAM_LOCATION,
                    event.getPartialTick(), 1.0F, gameTime, yOffset, level.getHeight(), COLOR, 0.2F, 0.25F);
            poseStack.popPose();
            drew = true;
        }

        if (drew) {
            buffers.endBatch(RenderType.beaconBeam(BeaconRenderer.BEAM_LOCATION, false));
            buffers.endBatch(RenderType.beaconBeam(BeaconRenderer.BEAM_LOCATION, true));
        }
    }
}
