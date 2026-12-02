package fr.lapapeterie.essentials.data;

import com.google.gson.reflect.TypeToken;
import fr.lapapeterie.essentials.LaPapeterieEssentials;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** Stockage des données du mod dans le dossier du monde : &lt;monde&gt;/lapapeterie_essentials/ */
public final class DataStore {
    private static final Type LOC_MAP = new TypeToken<TreeMap<String, Loc>>() {}.getType();

    private static Path dir;
    private static final Map<UUID, PlayerData> PLAYERS = new HashMap<>();
    private static TreeMap<String, Loc> warps = new TreeMap<>();
    private static TreeMap<String, Loc> jails = new TreeMap<>();
    private static Loc spawn;

    private DataStore() {}

    public static Path dir() {
        return dir;
    }

    public static synchronized void init(MinecraftServer server) {
        dir = server.getWorldPath(LevelResource.ROOT).resolve(LaPapeterieEssentials.MODID);
        try {
            Files.createDirectories(dir.resolve("joueurs"));
        } catch (IOException e) {
            LaPapeterieEssentials.LOGGER.error("Impossible de créer {}", dir, e);
        }
        PLAYERS.clear();
        warps = readLocs("warps.json");
        jails = readLocs("prisons.json");
        Path s = dir.resolve("spawn.json");
        spawn = Files.exists(s) ? Json.read(s, Loc.class) : null;
    }

    private static TreeMap<String, Loc> readLocs(String name) {
        Path f = dir.resolve(name);
        TreeMap<String, Loc> m = Files.exists(f) ? Json.read(f, LOC_MAP) : null;
        return m != null ? m : new TreeMap<>();
    }

    // ------------------------------------------------------------ joueurs

    public static synchronized PlayerData get(UUID id) {
        return PLAYERS.computeIfAbsent(id, k -> {
            Path f = dir.resolve("joueurs").resolve(k + ".json");
            PlayerData d = Files.exists(f) ? Json.read(f, PlayerData.class) : null;
            if (d == null) d = new PlayerData();
            d.fix();
            return d;
        });
    }

    /** Vrai si le joueur a déjà des données (déjà venu sur le serveur). */
    public static synchronized boolean exists(UUID id) {
        return PLAYERS.containsKey(id) || Files.exists(dir.resolve("joueurs").resolve(id + ".json"));
    }

    public static synchronized void save(UUID id) {
        PlayerData d = PLAYERS.get(id);
        if (d != null && dir != null) Json.write(dir.resolve("joueurs").resolve(id + ".json"), d);
    }

    public static synchronized void unload(UUID id) {
        save(id);
        PLAYERS.remove(id);
    }

    public static synchronized void saveAll() {
        if (dir == null) return;
        for (UUID id : PLAYERS.keySet()) save(id);
    }

    // ------------------------------------------------------------ warps / prisons / spawn

    public static synchronized Map<String, Loc> warps() {
        return warps;
    }

    public static synchronized void saveWarps() {
        Json.write(dir.resolve("warps.json"), warps);
    }

    public static synchronized Map<String, Loc> jails() {
        return jails;
    }

    public static synchronized void saveJails() {
        Json.write(dir.resolve("prisons.json"), jails);
    }

    public static synchronized Loc spawn() {
        return spawn;
    }

    public static synchronized void setSpawn(Loc loc) {
        spawn = loc;
        Json.write(dir.resolve("spawn.json"), loc);
    }
}
