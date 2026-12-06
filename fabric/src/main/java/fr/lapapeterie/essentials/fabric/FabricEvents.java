package fr.lapapeterie.essentials.fabric;

import fr.lapapeterie.essentials.command.ChatCommands;
import fr.lapapeterie.essentials.command.ModerationCommands;
import fr.lapapeterie.essentials.config.EssConfig;
import fr.lapapeterie.essentials.config.Messages;
import fr.lapapeterie.essentials.data.DataStore;
import fr.lapapeterie.essentials.data.Loc;
import fr.lapapeterie.essentials.data.PlayerData;
import fr.lapapeterie.essentials.perm.Perms;
import fr.lapapeterie.essentials.perm.Roles;
import fr.lapapeterie.essentials.service.Afk;
import fr.lapapeterie.essentials.service.Teleports;
import fr.lapapeterie.essentials.service.Tpa;
import fr.lapapeterie.essentials.service.Vanish;
import fr.lapapeterie.essentials.util.Text;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/**
 * Version Fabric de ServerEvents (Forge) : mêmes règles, branchées sur la Fabric API
 * et, quand elle n'a pas l'événement, sur les mixins du paquet mixin (qui appellent les méthodes statiques ci-dessous).
 */
public final class FabricEvents {
    private static final Map<UUID, Vec3> frozenAt = new HashMap<>();
    private static MinecraftServer server;
    private static int ticks;

    private FabricEvents() {}

    public static MinecraftServer server() {
        return server;
    }

    public static void register() {
        ServerLifecycleEvents.SERVER_STARTING.register(s -> {
            server = s;
            Messages.load();
            Roles.loadRoles();
            DataStore.init(s);
            Roles.loadAssignments(DataStore.dir());
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
            DataStore.saveAll();
            Roles.saveAssignments();
            server = null;
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, s) -> onLogin(handler.player));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, s) -> onLogout(handler.player));
        ServerMessageEvents.ALLOW_CHAT_MESSAGE.register((message, p, params) -> allowChat(p, message.signedContent()));

        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayer p && EssConfig.BACK_ON_DEATH.get() && Perms.has(p, "essentials.back.ondeath")) {
                DataStore.get(p.getUUID()).dernierePosition = Loc.of(p);
            }
        });
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, p, alive) -> {
            if (!alive) onRespawn(p); // alive = retour de l'End
        });
        // god
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) ->
                !(entity instanceof ServerPlayer p && DataStore.get(p.getUUID()).god && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)));

        // prison / gel : interdictions (poser un bloc passe par le clic droit)
        PlayerBlockBreakEvents.BEFORE.register((level, p, pos, state, be) -> !restricted(p));
        UseBlockCallback.EVENT.register((p, level, hand, hit) -> !level.isClientSide && restricted(p) ? InteractionResult.FAIL : InteractionResult.PASS);
        UseEntityCallback.EVENT.register((p, level, hand, e, hit) -> !level.isClientSide && restricted(p) ? InteractionResult.FAIL : InteractionResult.PASS);

        ServerTickEvents.END_SERVER_TICK.register(FabricEvents::onServerTick);
    }

    // ================================================================= connexion

    private static void onLogin(ServerPlayer p) {
        UUID id = p.getUUID();
        boolean firstJoin = !DataStore.exists(id);
        PlayerData data = DataStore.get(id);
        long now = System.currentTimeMillis();
        if (firstJoin) data.premiereConnexion = now;
        data.derniereConnexion = now;
        data.nom = p.getGameProfile().getName();
        data.derniereIp = p.getIpAddress();
        DataStore.save(id);
        Roles.updateName(id, data.nom);

        Vanish.onJoin(p);
        Afk.activity(p);
        p.refreshTabListName();

        if (firstJoin && EssConfig.SPAWN_ON_FIRST_JOIN.get() && DataStore.spawn() != null) DataStore.spawn().teleport(p);
        if (EssConfig.MOTD_ON_JOIN.get() && Perms.has(p, "essentials.motd")) ChatCommands.sendMotd(p.createCommandSourceStack());
        if (data.unreadMails() > 0 && Perms.has(p, "essentials.mail")) Messages.send(p, "mail_nouveau", data.unreadMails());
        if (data.isJailed()) {
            Loc jail = DataStore.jails().get(data.prison);
            if (jail != null) jail.teleport(p);
        }
    }

    private static void onLogout(ServerPlayer p) {
        UUID id = p.getUUID();
        DataStore.get(id).derniereDeconnexion = System.currentTimeMillis();
        DataStore.unload(id);
        Vanish.onLeave(p);
        Afk.onLeave(id);
        Tpa.clear(id);
        Teleports.cancel(id);
        ChatCommands.forget(id);
        frozenAt.remove(id);
    }

    // ================================================================= noms (PlayerMixin, ServerPlayerMixin)

    /** Surnom à la place du pseudo, ou null. */
    public static Component nick(ServerPlayer p) {
        if (DataStore.dir() == null) return null;
        String nick = DataStore.get(p.getUUID()).surnom;
        return nick == null ? null : Component.literal(Text.colorize(EssConfig.NICK_PREFIX.get() + nick + "&r"));
    }

    /** Nom dans la liste Tab, ou null pour le nom vanilla. */
    public static Component tabName(ServerPlayer p) {
        if (DataStore.dir() == null) return null;
        if (!EssConfig.TAB_PREFIX.get() && !Afk.isAfk(p)) return null;
        String prefix = EssConfig.TAB_PREFIX.get() ? Roles.prefix(p.getUUID()) : "";
        String suffix = EssConfig.TAB_PREFIX.get() ? Roles.suffix(p.getUUID()) : "";
        String text = Text.colorize(prefix) + p.getDisplayName().getString() + "§r" + Text.colorize(suffix);
        if (Afk.isAfk(p)) text += Messages.text("tag_afk");
        return Component.literal(text);
    }

    // ================================================================= chat

    /** false = le message vanilla est annulé (muet, ou remplacé par le format du mod). */
    private static boolean allowChat(ServerPlayer p, String raw) {
        PlayerData data = DataStore.get(p.getUUID());
        Afk.activity(p);
        if (data.isMuted()) {
            String remaining = data.finMute > 0 ? Text.formatDuration(data.finMute - System.currentTimeMillis()) : Messages.text("permanent");
            Messages.send(p, "mute_actif", remaining);
            return false;
        }
        if (!EssConfig.CHAT_FORMAT_ENABLED.get()) return true;

        String message = Perms.has(p, "essentials.chat.color") ? Text.colorize(raw) : raw;
        String line = Text.colorize(EssConfig.CHAT_FORMAT.get())
                .replace("{prefixe}", Text.colorize(Roles.prefix(p.getUUID())))
                .replace("{suffixe}", Text.colorize(Roles.suffix(p.getUUID())))
                .replace("{pseudo}", p.getGameProfile().getName())
                .replace("{nom}", p.getDisplayName().getString())
                .replace("{message}", message);
        Component c = Component.literal(line);
        p.server.sendSystemMessage(c);
        String sender = p.getUUID().toString();
        for (ServerPlayer target : p.server.getPlayerList().getPlayers()) {
            if (target != p && DataStore.get(target.getUUID()).ignores.contains(sender)) continue;
            target.sendSystemMessage(c);
        }
        return false;
    }

    // ================================================================= commandes (CommandsMixin)

    /** true = la commande est bloquée (prison, muet). */
    public static boolean blockCommand(ServerPlayer p, String input) {
        input = input.trim();
        if (input.startsWith("/")) input = input.substring(1);
        String root = input.split(" ", 2)[0].toLowerCase(Locale.ROOT);
        if (root.contains(":")) root = root.substring(root.indexOf(':') + 1);
        Afk.activity(p);
        PlayerData data = DataStore.get(p.getUUID());
        if (data.isJailed() && !EssConfig.JAIL_ALLOWED_COMMANDS.get().contains(root)) {
            Messages.send(p, "prison_commande");
            return true;
        }
        if (data.isMuted() && EssConfig.MUTE_BLOCKED_COMMANDS.get().contains(root)) {
            String remaining = data.finMute > 0 ? Text.formatDuration(data.finMute - System.currentTimeMillis()) : Messages.text("permanent");
            Messages.send(p, "mute_actif", remaining);
            return true;
        }
        return false;
    }

    /** /tp et /teleport vanilla (TeleportCommandMixin) : position de départ pour /back. */
    public static void onTeleportCommand(ServerPlayer p) {
        DataStore.get(p.getUUID()).dernierePosition = Loc.of(p);
    }

    // ================================================================= vanish (ServerEntityMixin)

    public static void onStartTracking(ServerPlayer target, ServerPlayer viewer) {
        if (Vanish.isVanished(target) && !Vanish.canSee(viewer, target)) Vanish.hideFrom(target, viewer);
    }

    // ================================================================= réapparition, interdictions, ticks

    private static void onRespawn(ServerPlayer p) {
        PlayerData data = DataStore.get(p.getUUID());
        if (data.isJailed()) {
            Loc jail = DataStore.jails().get(data.prison);
            if (jail != null) jail.teleport(p);
            return;
        }
        if (EssConfig.RESPAWN_AT_SPAWN.get() && p.getRespawnPosition() == null && DataStore.spawn() != null) {
            DataStore.spawn().teleport(p);
        }
    }

    private static boolean restricted(Object entity) {
        if (!(entity instanceof ServerPlayer p)) return false;
        PlayerData d = DataStore.get(p.getUUID());
        return d.isJailed() || d.gele;
    }

    private static void onServerTick(MinecraftServer server) {
        // gel (équivalent du PlayerTickEvent Forge)
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (DataStore.get(p.getUUID()).gele) {
                Vec3 at = frozenAt.computeIfAbsent(p.getUUID(), k -> p.position());
                if (p.position().distanceToSqr(at) > 0.01) p.connection.teleport(at.x, at.y, at.z, p.getYRot(), p.getXRot());
            } else {
                frozenAt.remove(p.getUUID());
            }
        }
        Teleports.tick(server);
        if (++ticks % 20 != 0) return;

        Afk.tick(server);
        long now = System.currentTimeMillis();
        int radius = EssConfig.JAIL_RADIUS.get();
        for (ServerPlayer p : List.copyOf(server.getPlayerList().getPlayers())) {
            PlayerData data = DataStore.get(p.getUUID());
            if (data.god && p.getFoodData().getFoodLevel() < 20) p.getFoodData().setFoodLevel(20);
            if (data.muet && !data.isMuted()) {
                DataStore.save(p.getUUID());
                Messages.send(p, "mute_leve");
            }
            if (data.isJailed()) {
                if (data.finPrison > 0 && now >= data.finPrison) {
                    ModerationCommands.release(server, p.getUUID(), p);
                    continue;
                }
                Loc jail = DataStore.jails().get(data.prison);
                if (jail != null && jail.distanceSqr(p) > (double) radius * radius) {
                    jail.teleport(p);
                    Messages.send(p, "prison_ramene");
                }
            }
        }
    }
}
