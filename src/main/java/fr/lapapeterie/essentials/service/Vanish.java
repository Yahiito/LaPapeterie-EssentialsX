package fr.lapapeterie.essentials.service;

import com.mojang.datafixers.util.Pair;
import fr.lapapeterie.essentials.perm.Perms;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.protocol.game.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import java.util.*;

/**
 * Vanish côté serveur uniquement : le joueur caché est retiré de la liste Tab et son entité est
 * supprimée chez les joueurs qui n'ont pas essentials.vanish.see.
 */
public final class Vanish {
    private static final Set<UUID> VANISHED = new HashSet<>();

    private Vanish() {}

    public static boolean isVanished(ServerPlayer p) {
        return VANISHED.contains(p.getUUID());
    }

    public static boolean canSee(ServerPlayer viewer, ServerPlayer target) {
        return viewer == target || !isVanished(target) || Perms.has(viewer, "essentials.vanish.see");
    }

    public static boolean canSee(CommandSourceStack source, ServerPlayer target) {
        return !(source.getEntity() instanceof ServerPlayer viewer) || canSee(viewer, target);
    }

    public static void set(ServerPlayer p, boolean vanished) {
        MinecraftServer server = p.server;
        if (vanished) {
            if (!VANISHED.add(p.getUUID())) return;
            for (ServerPlayer other : server.getPlayerList().getPlayers()) {
                if (!canSee(other, p)) hideFrom(p, other);
            }
        } else {
            if (!VANISHED.remove(p.getUUID())) return;
            for (ServerPlayer other : server.getPlayerList().getPlayers()) {
                if (other == p || Perms.has(other, "essentials.vanish.see")) continue;
                other.connection.send(ClientboundPlayerInfoUpdatePacket.createPlayerInitializing(List.of(p)));
                if (other.level() == p.level() && other.distanceTo(p) < server.getPlayerList().getViewDistance() * 16) {
                    showEntity(p, other);
                }
            }
        }
    }

    /** Cache le joueur vanish à un joueur (Tab + entité). */
    public static void hideFrom(ServerPlayer vanished, ServerPlayer viewer) {
        viewer.connection.send(new ClientboundRemoveEntitiesPacket(vanished.getId()));
        viewer.connection.send(new ClientboundPlayerInfoRemovePacket(List.of(vanished.getUUID())));
    }

    private static void showEntity(ServerPlayer p, ServerPlayer viewer) {
        viewer.connection.send(new ClientboundAddPlayerPacket(p));
        var data = p.getEntityData().getNonDefaultValues();
        if (data != null) viewer.connection.send(new ClientboundSetEntityDataPacket(p.getId(), data));
        List<Pair<EquipmentSlot, ItemStack>> equipment = new ArrayList<>();
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = p.getItemBySlot(slot);
            if (!stack.isEmpty()) equipment.add(Pair.of(slot, stack.copy()));
        }
        if (!equipment.isEmpty()) viewer.connection.send(new ClientboundSetEquipmentPacket(p.getId(), equipment));
        viewer.connection.send(new ClientboundRotateHeadPacket(p, (byte) Math.floor(p.getYHeadRot() * 256.0F / 360.0F)));
    }

    /** À la connexion d'un joueur : lui cacher les joueurs déjà en vanish. */
    public static void onJoin(ServerPlayer joined) {
        for (ServerPlayer other : joined.server.getPlayerList().getPlayers()) {
            if (other != joined && isVanished(other) && !canSee(joined, other)) hideFrom(other, joined);
        }
    }

    public static void onLeave(ServerPlayer p) {
        VANISHED.remove(p.getUUID());
    }

    public static int count() {
        return VANISHED.size();
    }
}
