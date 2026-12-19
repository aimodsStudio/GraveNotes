package com.aimodsstudio.gravenotes.text;

import com.aimodsstudio.gravenotes.GraveConfig;
import com.aimodsstudio.gravenotes.data.DeathRecord;
import com.aimodsstudio.gravenotes.data.ItemEntry;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Builds every chat component the mod prints. Text lives in the lang files; this only assembles it. */
public final class DeathFormat {
    private static final DateTimeFormatter SHORT_TIME = DateTimeFormatter.ofPattern("dd.MM HH:mm");
    private static final DateTimeFormatter FULL_TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss");
    private static final String[] SLOTS = {"hotbar", "inventory", "armor", "offhand"};

    private DeathFormat() {
    }

    public static Component listHeader(int shown) {
        return Component.translatable("gravenotes.list.header", shown).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
    }

    /** One line of the {@code /deaths} list. Clicking the main part lights the beam. */
    public static Component listEntry(DeathRecord r) {
        MutableComponent main = Component.literal("");
        main.append(Component.literal("#" + r.id + " ").withStyle(ChatFormatting.GOLD));
        main.append(Component.literal(shortTime(r.time) + " ").withStyle(ChatFormatting.GRAY));
        main.append(dimension(r.dimension));
        main.append(Component.literal(" " + coords(r)).withStyle(ChatFormatting.AQUA));
        main.withStyle(style -> style
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/deaths beacon " + r.id))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, tooltip(r))));

        MutableComponent line = Component.literal("");
        line.append(main);
        line.append(" ");
        line.append(buttons(r));
        return line;
    }

    /** Printed to the player right after dying. */
    public static List<Component> announce(DeathRecord r) {
        List<Component> out = new ArrayList<>();
        out.add(Component.translatable("gravenotes.announce.title", r.id).withStyle(ChatFormatting.RED, ChatFormatting.BOLD));

        MutableComponent where = Component.literal("  ");
        where.append(dimension(r.dimension));
        where.append(Component.literal("  " + coords(r)).withStyle(ChatFormatting.AQUA));
        out.add(where);

        out.add(Component.literal("  ").append(cause(r).copy().withStyle(ChatFormatting.GRAY)));

        MutableComponent line = Component.literal("  ");
        line.append(buttons(r));
        out.add(line);
        return out;
    }

    /** Everything the {@code /deaths view <id>} command prints. */
    public static List<Component> view(DeathRecord r) {
        List<Component> out = new ArrayList<>();
        out.add(Component.translatable("gravenotes.view.header", r.id).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));

        MutableComponent where = Component.literal("");
        where.append(Component.literal(fullTime(r.time) + "  ").withStyle(ChatFormatting.GRAY));
        where.append(dimension(r.dimension));
        where.append(Component.literal("  " + coords(r)).withStyle(ChatFormatting.AQUA));
        out.add(where);
        out.add(cause(r).copy().withStyle(ChatFormatting.GRAY));

        if (r.voidDeath) {
            out.add(Component.translatable("gravenotes.view.void").withStyle(ChatFormatting.RED));
        }
        if (r.keepInventory) {
            out.add(Component.translatable("gravenotes.view.keepinventory").withStyle(ChatFormatting.GREEN));
            return out;
        }
        if (r.items.isEmpty()) {
            out.add(Component.translatable("gravenotes.view.noitems").withStyle(ChatFormatting.GRAY));
            return out;
        }

        for (String slot : SLOTS) {
            List<ItemEntry> group = new ArrayList<>();
            for (ItemEntry e : r.items) {
                if (slot.equals(e.slot)) {
                    group.add(e);
                }
            }
            if (group.isEmpty()) {
                continue;
            }
            MutableComponent line = Component.translatable("gravenotes.slot." + slot).withStyle(ChatFormatting.YELLOW);
            line.append(Component.literal(" (" + group.size() + "): ").withStyle(ChatFormatting.YELLOW));
            for (int i = 0; i < group.size(); i++) {
                if (i > 0) {
                    line.append(Component.literal(", ").withStyle(ChatFormatting.DARK_GRAY));
                }
                line.append(item(group.get(i)));
            }
            out.add(line);
        }
        out.add(Component.translatable("gravenotes.view.total", r.items.size()).withStyle(ChatFormatting.DARK_GRAY));
        return out;
    }

    public static MutableComponent dimension(String dim) {
        if (dim == null) {
            return Component.literal("?").withStyle(ChatFormatting.GRAY);
        }
        return switch (dim) {
            case "minecraft:overworld" -> Component.translatable("gravenotes.dim.overworld").withStyle(ChatFormatting.GREEN);
            case "minecraft:the_nether" -> Component.translatable("gravenotes.dim.the_nether").withStyle(ChatFormatting.RED);
            case "minecraft:the_end" -> Component.translatable("gravenotes.dim.the_end").withStyle(ChatFormatting.LIGHT_PURPLE);
            default -> Component.literal(dim).withStyle(ChatFormatting.GRAY);
        };
    }

    public static String coords(DeathRecord r) {
        return r.x + " " + r.y + " " + r.z;
    }

    /** The death message, rebuilt from JSON so the client shows it in its own language. */
    public static Component cause(DeathRecord r) {
        if (r.causeJson != null) {
            try {
                MutableComponent parsed = Component.Serializer.fromJson(r.causeJson);
                if (parsed != null) {
                    return parsed;
                }
            } catch (Exception ignored) {
                // fall through to the plain text
            }
        }
        return Component.literal(r.causeText == null ? "?" : r.causeText);
    }

    private static Component buttons(DeathRecord r) {
        MutableComponent line = Component.literal("");
        line.append(button("gravenotes.button.beam", Component.translatable("gravenotes.button.beam.tip", GraveConfig.BEAM_SECONDS.get()),
                ChatFormatting.GREEN, new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/deaths beacon " + r.id)));
        line.append(" ");
        line.append(button("gravenotes.button.items", Component.translatable("gravenotes.button.items.tip"),
                ChatFormatting.YELLOW, new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/deaths view " + r.id)));
        line.append(" ");
        line.append(button("gravenotes.button.copy", Component.translatable("gravenotes.button.copy.tip"),
                ChatFormatting.AQUA, new ClickEvent(ClickEvent.Action.COPY_TO_CLIPBOARD, coords(r))));
        return line;
    }

    private static Component button(String labelKey, Component tip, ChatFormatting color, ClickEvent click) {
        MutableComponent label = Component.literal("[").append(Component.translatable(labelKey)).append("]");
        return label.withStyle(style -> style
                .withColor(color)
                .withClickEvent(click)
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, tip)));
    }

    private static Component tooltip(DeathRecord r) {
        MutableComponent tip = Component.literal("");
        tip.append(Component.literal(fullTime(r.time)).withStyle(ChatFormatting.GRAY));
        tip.append("\n");
        tip.append(Component.translatable("gravenotes.tip.cause", cause(r)).withStyle(ChatFormatting.WHITE));
        tip.append("\n");
        if (r.voidDeath) {
            tip.append(Component.translatable("gravenotes.tip.void").withStyle(ChatFormatting.RED));
        } else if (r.keepInventory) {
            tip.append(Component.translatable("gravenotes.tip.keepinventory").withStyle(ChatFormatting.GREEN));
        } else {
            tip.append(Component.translatable("gravenotes.tip.items", r.items.size()).withStyle(ChatFormatting.YELLOW));
        }
        tip.append("\n");
        tip.append(Component.translatable("gravenotes.tip.click").withStyle(ChatFormatting.DARK_GREEN));
        return tip;
    }

    /** A stack as a hoverable item name with its count; falls back to plain text for removed items. */
    private static Component item(ItemEntry e) {
        MutableComponent name;
        try {
            Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(e.id));
            if (item == null || item == Items.AIR) {
                throw new IllegalStateException("unknown item " + e.id);
            }
            ItemStack stack = new ItemStack(item, Math.max(1, e.count));
            if (e.nbt != null) {
                stack.setTag(TagParser.parseTag(e.nbt));
            }
            name = stack.getDisplayName().copy();
        } catch (Exception ex) {
            name = Component.literal("[" + e.name + "]").withStyle(ChatFormatting.GRAY);
        }
        return name.append(Component.literal(" \u00d7" + e.count).withStyle(ChatFormatting.GRAY));
    }

    private static String shortTime(long millis) {
        return SHORT_TIME.format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()));
    }

    private static String fullTime(long millis) {
        return FULL_TIME.format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()));
    }
}
