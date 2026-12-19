package com.aimodsstudio.gravenotes.event;

import com.aimodsstudio.gravenotes.GraveConfig;
import com.aimodsstudio.gravenotes.data.DeathRecord;
import com.aimodsstudio.gravenotes.data.ItemEntry;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;

/** Builds a {@link DeathRecord} snapshot from a player who is about to die. */
public final class DeathCapture {
    /** Stacks with huge NBT (shulker boxes, written books) are stored without it to keep the journal small. */
    private static final int MAX_NBT_LENGTH = 8192;

    private DeathCapture() {
    }

    public static DeathRecord capture(ServerPlayer player, DamageSource source) {
        DeathRecord r = new DeathRecord();
        r.time = System.currentTimeMillis();
        r.dimension = player.level().dimension().location().toString();

        BlockPos pos = player.blockPosition();
        r.x = pos.getX();
        r.y = pos.getY();
        r.z = pos.getZ();
        r.voidDeath = pos.getY() < player.level().getMinBuildHeight();

        Component message = source.getLocalizedDeathMessage(player);
        r.causeText = message.getString();
        r.causeJson = Component.Serializer.toJson(message);

        r.keepInventory = player.isSpectator()
                || player.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY);

        if (!r.keepInventory && GraveConfig.RECORD_ITEMS.get()) {
            collect(player.getInventory(), r.items);
        }
        return r;
    }

    private static void collect(Inventory inv, List<ItemEntry> out) {
        for (int i = 0; i < inv.items.size(); i++) {
            add(inv.items.get(i), i < 9 ? "hotbar" : "inventory", out);
        }
        for (ItemStack stack : inv.armor) {
            add(stack, "armor", out);
        }
        for (ItemStack stack : inv.offhand) {
            add(stack, "offhand", out);
        }
    }

    private static void add(ItemStack stack, String slot, List<ItemEntry> out) {
        if (stack.isEmpty()) {
            return;
        }
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (key == null) {
            return;
        }
        ItemEntry e = new ItemEntry();
        e.id = key.toString();
        e.count = stack.getCount();
        e.name = stack.getHoverName().getString();
        e.slot = slot;

        CompoundTag tag = stack.getTag();
        if (tag != null) {
            String snbt = tag.toString();
            if (snbt.length() <= MAX_NBT_LENGTH) {
                e.nbt = snbt;
            }
        }
        out.add(e);
    }
}
