package fr.lapapeterie.essentials.service;

import fr.lapapeterie.essentials.config.EssConfig;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Demandes /tpa et /tpahere en attente (une par joueur ciblé, la plus récente). */
public final class Tpa {
    /** here = false : le demandeur vient vers la cible ; here = true : la cible va vers le demandeur. */
    public record Request(UUID from, UUID to, boolean here, long time) {
        public boolean expired() {
            return System.currentTimeMillis() - time > EssConfig.TPA_TIMEOUT.get() * 1000L;
        }
    }

    private static final Map<UUID, Request> BY_TARGET = new HashMap<>();

    private Tpa() {}

    public static void add(Request r) {
        BY_TARGET.put(r.to(), r);
    }

    /** Demande reçue par ce joueur (null si aucune ou expirée). */
    public static Request received(UUID target) {
        Request r = BY_TARGET.get(target);
        if (r != null && r.expired()) {
            BY_TARGET.remove(target);
            return null;
        }
        return r;
    }

    public static void remove(UUID target) {
        BY_TARGET.remove(target);
    }

    /** Annule les demandes envoyées par ce joueur ; renvoie le nombre annulé. */
    public static int cancelFrom(UUID from) {
        int before = BY_TARGET.size();
        BY_TARGET.values().removeIf(r -> r.from().equals(from));
        return before - BY_TARGET.size();
    }

    public static void clear(UUID id) {
        BY_TARGET.remove(id);
        cancelFrom(id);
    }
}
