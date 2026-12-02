package fr.lapapeterie.essentials.service;

import fr.lapapeterie.essentials.config.EssConfig;
import fr.lapapeterie.essentials.config.Messages;
import fr.lapapeterie.essentials.perm.Perms;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.*;

/** Statut AFK : manuel (/afk) ou automatique après inactivité. */
public final class Afk {
    private static final Set<UUID> AFK = new HashSet<>();
    private static final Map<UUID, Long> LAST_ACTIVE = new HashMap<>();
    private static final Map<UUID, Long> LAST_POSE = new HashMap<>();

    private Afk() {}

    public static boolean isAfk(ServerPlayer p) {
        return AFK.contains(p.getUUID());
    }

    public static void set(ServerPlayer p, boolean afk) {
        boolean changed = afk ? AFK.add(p.getUUID()) : AFK.remove(p.getUUID());
        if (!afk) LAST_ACTIVE.put(p.getUUID(), System.currentTimeMillis());
        if (changed && !Vanish.isVanished(p)) {
            Messages.broadcast(p.server, afk ? "afk_on" : "afk_off", Messages.name(p));
        }
        p.refreshTabListName();
    }

    /** Le joueur a fait quelque chose (chat, commande, mouvement). */
    public static void activity(ServerPlayer p) {
        LAST_ACTIVE.put(p.getUUID(), System.currentTimeMillis());
        if (AFK.contains(p.getUUID())) set(p, false);
    }

    public static void onLeave(UUID id) {
        AFK.remove(id);
        LAST_ACTIVE.remove(id);
        LAST_POSE.remove(id);
    }

    /** Appelé une fois par seconde. */
    public static void tick(MinecraftServer server) {
        long now = System.currentTimeMillis();
        int auto = EssConfig.AFK_AUTO.get();
        int kick = EssConfig.AFK_KICK.get();
        for (ServerPlayer p : List.copyOf(server.getPlayerList().getPlayers())) {
            UUID id = p.getUUID();
            long pose = Double.hashCode(p.getX()) * 31L + Double.hashCode(p.getZ()) * 17L
                    + Float.hashCode(p.getYRot()) * 7L + Float.hashCode(p.getXRot());
            Long previous = LAST_POSE.put(id, pose);
            if (previous != null && previous != pose) activity(p);
            long idle = now - LAST_ACTIVE.computeIfAbsent(id, k -> now);
            if (auto > 0 && !AFK.contains(id) && idle >= auto * 1000L) set(p, true);
            if (kick > 0 && idle >= kick * 1000L && !Perms.has(p, "essentials.afk.kickexempt")) {
                p.connection.disconnect(Messages.comp("afk_expulse"));
            }
        }
    }
}
