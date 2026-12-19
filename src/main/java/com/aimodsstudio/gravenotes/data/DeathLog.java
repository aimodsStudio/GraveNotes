package com.aimodsstudio.gravenotes.data;

import com.aimodsstudio.gravenotes.GraveConfig;
import com.aimodsstudio.gravenotes.GraveNotes;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Local JSON journal. One file per player: {@code <world>/gravenotes/<uuid>.json}.
 * Must only be used from the server thread.
 */
public final class DeathLog {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final LevelResource DIR = new LevelResource("gravenotes");
    private static final Map<UUID, PlayerLog> CACHE = new HashMap<>();

    /** File layout. */
    public static final class PlayerLog {
        public int version = 1;
        public String player;
        public int nextId = 1;
        public List<DeathRecord> deaths = new ArrayList<>();
    }

    private DeathLog() {
    }

    /** Stores a new record, assigns its id and writes the journal to disk. */
    public static DeathRecord add(MinecraftServer server, UUID uuid, String playerName, DeathRecord record) {
        PlayerLog log = get(server, uuid);
        log.player = playerName;
        record.id = log.nextId++;
        log.deaths.add(record);

        int max = GraveConfig.MAX_RECORDS.get();
        while (log.deaths.size() > max) {
            log.deaths.remove(0);
        }
        save(server, uuid, log);
        return record;
    }

    /** Newest first. */
    public static List<DeathRecord> recent(MinecraftServer server, UUID uuid, int limit) {
        List<DeathRecord> all = get(server, uuid).deaths;
        List<DeathRecord> out = new ArrayList<>();
        for (int i = all.size() - 1; i >= 0 && out.size() < limit; i--) {
            out.add(all.get(i));
        }
        return out;
    }

    public static DeathRecord find(MinecraftServer server, UUID uuid, int id) {
        for (DeathRecord r : get(server, uuid).deaths) {
            if (r.id == id) {
                return r;
            }
        }
        return null;
    }

    public static int count(MinecraftServer server, UUID uuid) {
        return get(server, uuid).deaths.size();
    }

    /** Removes every record of the player; returns how many were removed. */
    public static int clear(MinecraftServer server, UUID uuid) {
        PlayerLog log = get(server, uuid);
        int n = log.deaths.size();
        log.deaths.clear();
        save(server, uuid, log);
        return n;
    }

    /** Drops in-memory state (call when the server stops so worlds never mix). */
    public static void clearCache() {
        CACHE.clear();
    }

    private static PlayerLog get(MinecraftServer server, UUID uuid) {
        return CACHE.computeIfAbsent(uuid, id -> load(server, id));
    }

    private static Path file(MinecraftServer server, UUID uuid) {
        return server.getWorldPath(DIR).resolve(uuid + ".json");
    }

    private static PlayerLog load(MinecraftServer server, UUID uuid) {
        Path f = file(server, uuid);
        if (Files.isRegularFile(f)) {
            try (Reader reader = Files.newBufferedReader(f, StandardCharsets.UTF_8)) {
                PlayerLog log = GSON.fromJson(reader, PlayerLog.class);
                if (log != null) {
                    if (log.deaths == null) {
                        log.deaths = new ArrayList<>();
                    }
                    for (DeathRecord r : log.deaths) {
                        if (r.items == null) {
                            r.items = new ArrayList<>();
                        }
                        log.nextId = Math.max(log.nextId, r.id + 1);
                    }
                    return log;
                }
            } catch (Exception e) {
                GraveNotes.LOGGER.error("GraveNotes: could not read {} - moving it aside and starting a new journal", f, e);
                try {
                    Files.move(f, f.resolveSibling(f.getFileName() + ".corrupt-" + System.currentTimeMillis()),
                            StandardCopyOption.REPLACE_EXISTING);
                } catch (IOException ignored) {
                    // nothing more we can do
                }
            }
        }
        return new PlayerLog();
    }

    private static void save(MinecraftServer server, UUID uuid, PlayerLog log) {
        Path f = file(server, uuid);
        Path tmp = f.resolveSibling(f.getFileName() + ".tmp");
        try {
            Files.createDirectories(f.getParent());
            try (Writer writer = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
                GSON.toJson(log, writer);
            }
            try {
                Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            GraveNotes.LOGGER.error("GraveNotes: could not save {}", f, e);
        }
    }
}
