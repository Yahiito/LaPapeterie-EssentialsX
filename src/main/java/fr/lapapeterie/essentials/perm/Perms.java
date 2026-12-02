package fr.lapapeterie.essentials.perm;

import fr.lapapeterie.essentials.config.EssConfig;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

/** Point d'entrée unique pour tester une permission. */
public final class Perms {
    private Perms() {}

    public static boolean has(ServerPlayer player, String node) {
        if (opsAll() && player.hasPermissions(4)) return true;
        return Roles.has(player.getUUID(), node);
    }

    /** La console, les blocs de commande et les fonctions ont toutes les permissions. */
    public static boolean has(CommandSourceStack source, String node) {
        if (source.getEntity() instanceof ServerPlayer p) return has(p, node);
        return true;
    }

    /** Pour un joueur peut-être hors ligne. */
    public static boolean has(MinecraftServer server, UUID id, String node) {
        ServerPlayer p = server.getPlayerList().getPlayer(id);
        return p != null ? has(p, node) : Roles.has(id, node);
    }

    private static boolean opsAll() {
        try {
            return EssConfig.OPS_ALL_PERMISSIONS.get();
        } catch (IllegalStateException e) {
            return false;
        }
    }

    /** Renvoie l'arbre des commandes aux joueurs connectés (après un changement de rôle). */
    public static void refresh(MinecraftServer server, UUID id) {
        ServerPlayer p = server.getPlayerList().getPlayer(id);
        if (p != null) {
            server.getCommands().sendCommands(p);
            p.refreshDisplayName();
            p.refreshTabListName();
        }
    }

    public static void refreshAll(MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) refresh(server, p.getUUID());
    }
}
