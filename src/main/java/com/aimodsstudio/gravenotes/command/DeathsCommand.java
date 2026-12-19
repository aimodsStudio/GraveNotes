package com.aimodsstudio.gravenotes.command;

import com.aimodsstudio.gravenotes.GraveConfig;
import com.aimodsstudio.gravenotes.data.DeathLog;
import com.aimodsstudio.gravenotes.data.DeathRecord;
import com.aimodsstudio.gravenotes.net.BeamPacket;
import com.aimodsstudio.gravenotes.net.ModNetwork;
import com.aimodsstudio.gravenotes.text.DeathFormat;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/**
 * <pre>
 * /deaths                 last 10 deaths
 * /deaths view &lt;id&gt;       items the player had before dying
 * /deaths beacon &lt;id&gt;     light a beam over the death spot
 * /deaths stop            remove beams
 * /deaths clear [confirm] erase own journal
 * </pre>
 */
public final class DeathsCommand {
    private static final int LIST_SIZE = 10;

    private static final SuggestionProvider<CommandSourceStack> RECENT_IDS = (ctx, builder) -> {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        return SharedSuggestionProvider.suggest(
                DeathLog.recent(ctx.getSource().getServer(), player.getUUID(), LIST_SIZE).stream()
                        .map(r -> String.valueOf(r.id)),
                builder);
    };

    private DeathsCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("deaths")
                .requires(src -> src.getEntity() instanceof ServerPlayer)
                .executes(DeathsCommand::list)
                .then(Commands.literal("view")
                        .then(Commands.argument("id", IntegerArgumentType.integer(1))
                                .suggests(RECENT_IDS)
                                .executes(DeathsCommand::view)))
                .then(Commands.literal("beacon")
                        .then(Commands.argument("id", IntegerArgumentType.integer(1))
                                .suggests(RECENT_IDS)
                                .executes(DeathsCommand::beacon)))
                .then(Commands.literal("stop")
                        .executes(DeathsCommand::stop))
                .then(Commands.literal("clear")
                        .executes(DeathsCommand::clearAsk)
                        .then(Commands.literal("confirm")
                                .executes(DeathsCommand::clearConfirm))));
    }

    private static int list(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        List<DeathRecord> recent = DeathLog.recent(ctx.getSource().getServer(), player.getUUID(), LIST_SIZE);
        if (recent.isEmpty()) {
            player.sendSystemMessage(Component.translatable("gravenotes.list.empty").withStyle(ChatFormatting.GRAY));
            return 0;
        }
        player.sendSystemMessage(DeathFormat.listHeader(recent.size()));
        for (DeathRecord r : recent) {
            player.sendSystemMessage(DeathFormat.listEntry(r));
        }
        return recent.size();
    }

    private static int view(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        DeathRecord r = find(ctx, player);
        if (r == null) {
            return 0;
        }
        for (Component line : DeathFormat.view(r)) {
            player.sendSystemMessage(line);
        }
        return 1;
    }

    private static int beacon(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        DeathRecord r = find(ctx, player);
        if (r == null) {
            return 0;
        }
        if (!ModNetwork.canShowBeam(player)) {
            player.sendSystemMessage(Component.translatable("gravenotes.beam.noclient").withStyle(ChatFormatting.RED));
            return 0;
        }

        int seconds = GraveConfig.BEAM_SECONDS.get();
        ResourceLocation dimension = new ResourceLocation(r.dimension);
        ModNetwork.send(player, new BeamPacket(dimension, new BlockPos(r.x, r.y, r.z), seconds * 20));

        player.sendSystemMessage(Component.translatable("gravenotes.beam.started",
                seconds, DeathFormat.coords(r), DeathFormat.dimension(r.dimension)).withStyle(ChatFormatting.GREEN));

        if (!player.level().dimension().location().equals(dimension)) {
            player.sendSystemMessage(Component.translatable("gravenotes.beam.other_dim").withStyle(ChatFormatting.YELLOW));
        }
        return 1;
    }

    private static int stop(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        if (ModNetwork.canShowBeam(player)) {
            ModNetwork.send(player, BeamPacket.clear());
        }
        player.sendSystemMessage(Component.translatable("gravenotes.beam.stopped").withStyle(ChatFormatting.GRAY));
        return 1;
    }

    private static int clearAsk(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        int n = DeathLog.count(ctx.getSource().getServer(), player.getUUID());
        player.sendSystemMessage(Component.translatable("gravenotes.clear.confirm", n).withStyle(ChatFormatting.YELLOW));
        return n;
    }

    private static int clearConfirm(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        int n = DeathLog.clear(ctx.getSource().getServer(), player.getUUID());
        player.sendSystemMessage(Component.translatable("gravenotes.clear.done", n).withStyle(ChatFormatting.GREEN));
        return n;
    }

    private static DeathRecord find(CommandContext<CommandSourceStack> ctx, ServerPlayer player) {
        int id = IntegerArgumentType.getInteger(ctx, "id");
        DeathRecord r = DeathLog.find(ctx.getSource().getServer(), player.getUUID(), id);
        if (r == null) {
            player.sendSystemMessage(Component.translatable("gravenotes.error.notfound", id).withStyle(ChatFormatting.RED));
        }
        return r;
    }
}
