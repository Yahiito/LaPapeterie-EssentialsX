package fr.lapapeterie.essentials.service;

import fr.lapapeterie.essentials.config.EssConfig;
import fr.lapapeterie.essentials.config.Messages;
import fr.lapapeterie.essentials.data.DataStore;
import fr.lapapeterie.essentials.data.Loc;
import fr.lapapeterie.essentials.perm.Perms;
import fr.lapapeterie.essentials.util.Text;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

/** Téléportations avec délai, temps de recharge et enregistrement de /back. */
public final class Teleports {
    private record Pending(Supplier<Loc> target, Vec3 start, long at) {}

    private static final Map<UUID, Pending> PENDING = new HashMap<>();
    private static final Map<UUID, Long> LAST = new HashMap<>();

    private Teleports() {}

    /** Téléportation « joueur » : applique le temps de recharge et le délai. */
    public static void request(ServerPlayer p, Loc target) {
        request(p, () -> target);
    }

    /** La cible est évaluée à la fin du délai (utile pour rejoindre un joueur qui bouge). */
    public static void request(ServerPlayer p, Supplier<Loc> target) {
        long now = System.currentTimeMillis();
        int cooldown = EssConfig.TELEPORT_COOLDOWN.get();
        if (cooldown > 0 && !Perms.has(p, "essentials.teleport.cooldown.bypass")) {
            long last = LAST.getOrDefault(p.getUUID(), 0L);
            long remaining = last + cooldown * 1000L - now;
            if (remaining > 0) {
                Messages.send(p, "tp_recharge", Text.formatDuration(remaining));
                return;
            }
        }
        int delay = EssConfig.TELEPORT_DELAY.get();
        if (delay > 0 && !Perms.has(p, "essentials.teleport.timer.bypass")) {
            PENDING.put(p.getUUID(), new Pending(target, p.position(), now + delay * 1000L));
            Messages.send(p, EssConfig.TELEPORT_CANCEL_ON_MOVE.get() ? "tp_delai_immobile" : "tp_delai", delay);
            return;
        }
        now(p, target.get());
    }

    /** Téléportation immédiate (enregistre la position actuelle pour /back). */
    public static boolean now(ServerPlayer p, Loc target) {
        if (target == null) {
            Messages.send(p, "tp_destination_invalide");
            return false;
        }
        Loc from = Loc.of(p);
        if (!target.teleport(p)) {
            Messages.send(p, "tp_destination_invalide");
            return false;
        }
        DataStore.get(p.getUUID()).dernierePosition = from;
        LAST.put(p.getUUID(), System.currentTimeMillis());
        return true;
    }

    public static void cancel(UUID id) {
        PENDING.remove(id);
    }

    public static void tick(MinecraftServer server) {
        if (PENDING.isEmpty()) return;
        long now = System.currentTimeMillis();
        Iterator<Map.Entry<UUID, Pending>> it = PENDING.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Pending> e = it.next();
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            Pending pending = e.getValue();
            if (p == null) {
                it.remove();
                continue;
            }
            if (EssConfig.TELEPORT_CANCEL_ON_MOVE.get() && p.position().distanceToSqr(pending.start()) > 0.25) {
                it.remove();
                Messages.send(p, "tp_annule_mouvement");
                continue;
            }
            if (now >= pending.at()) {
                it.remove();
                if (now(p, pending.target().get())) Messages.send(p, "tp_effectuee");
            }
        }
    }
}
