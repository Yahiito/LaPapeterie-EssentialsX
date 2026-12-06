package fr.lapapeterie.essentials.event;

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
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.CommandEvent;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.*;

public class ServerEvents {
    private final Map<UUID, Vec3> frozenAt = new HashMap<>();
    private int ticks;

    // ================================================================= cycle de vie

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        MinecraftServer server = event.getServer();
        Messages.load();
        Roles.loadRoles();
        DataStore.init(server);
        Roles.loadAssignments(DataStore.dir());
    }

    @SubscribeEvent
    public void onServerStopped(ServerStoppedEvent event) {
        DataStore.saveAll();
        Roles.saveAssignments();
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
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
        p.refreshDisplayName();
        p.refreshTabListName();

        if (firstJoin && EssConfig.SPAWN_ON_FIRST_JOIN.get() && DataStore.spawn() != null) {
            DataStore.spawn().teleport(p);
        }
        if (EssConfig.MOTD_ON_JOIN.get() && Perms.has(p, "essentials.motd")) {
            ChatCommands.sendMotd(p.createCommandSourceStack());
        }
        if (data.unreadMails() > 0 && Perms.has(p, "essentials.mail")) {
            Messages.send(p, "mail_nouveau", data.unreadMails());
        }
        if (data.isJailed()) {
            Loc jail = DataStore.jails().get(data.prison);
            if (jail != null) jail.teleport(p);
        }
    }

    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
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

    // ================================================================= noms

    @SubscribeEvent
    public void onNameFormat(PlayerEvent.NameFormat event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || DataStore.dir() == null) return;
        String nick = DataStore.get(p.getUUID()).surnom;
        if (nick != null) event.setDisplayname(Component.literal(Text.colorize(EssConfig.NICK_PREFIX.get() + nick + "&r")));
    }

    @SubscribeEvent
    public void onTabName(PlayerEvent.TabListNameFormat event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || DataStore.dir() == null) return;
        if (!EssConfig.TAB_PREFIX.get() && !Afk.isAfk(p)) return;
        String prefix = EssConfig.TAB_PREFIX.get() ? Roles.prefix(p.getUUID()) : "";
        String suffix = EssConfig.TAB_PREFIX.get() ? Roles.suffix(p.getUUID()) : "";
        String text = Text.colorize(prefix) + p.getDisplayName().getString() + "§r" + Text.colorize(suffix);
        if (Afk.isAfk(p)) text += Messages.text("tag_afk");
        event.setDisplayName(Component.literal(text));
    }

    // ================================================================= chat

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onChat(ServerChatEvent event) {
        ServerPlayer p = event.getPlayer();
        PlayerData data = DataStore.get(p.getUUID());
        Afk.activity(p);
        if (data.isMuted()) {
            event.setCanceled(true);
            String remaining = data.finMute > 0 ? Text.formatDuration(data.finMute - System.currentTimeMillis()) : Messages.text("permanent");
            Messages.send(p, "mute_actif", remaining);
            return;
        }
        if (!EssConfig.CHAT_FORMAT_ENABLED.get()) return;

        event.setCanceled(true);
        String message = event.getRawText();
        if (Perms.has(p, "essentials.chat.color")) message = Text.colorize(message);
        String line = Text.colorize(EssConfig.CHAT_FORMAT.get())
                .replace("{prefixe}", Text.colorize(Roles.prefix(p.getUUID())))
                .replace("{suffixe}", Text.colorize(Roles.suffix(p.getUUID())))
                .replace("{pseudo}", p.getGameProfile().getName())
                .replace("{nom}", p.getDisplayName().getString())
                .replace("{message}", message);
        Component c = Component.literal(line);
        MinecraftServer server = p.server;
        server.sendSystemMessage(c);
        String sender = p.getUUID().toString();
        for (ServerPlayer target : server.getPlayerList().getPlayers()) {
            if (target != p && DataStore.get(target.getUUID()).ignores.contains(sender)) continue;
            target.sendSystemMessage(c);
        }
    }

    // ================================================================= commandes (muet, prison, AFK)

    @SubscribeEvent
    public void onCommand(CommandEvent event) {
        if (!(event.getParseResults().getContext().getSource().getEntity() instanceof ServerPlayer p)) return;
        String input = event.getParseResults().getReader().getString().trim();
        if (input.startsWith("/")) input = input.substring(1);
        String root = input.split(" ", 2)[0].toLowerCase(Locale.ROOT);
        if (root.contains(":")) root = root.substring(root.indexOf(':') + 1);
        Afk.activity(p);
        PlayerData data = DataStore.get(p.getUUID());

        if (data.isJailed() && !EssConfig.JAIL_ALLOWED_COMMANDS.get().contains(root)) {
            event.setCanceled(true);
            Messages.send(p, "prison_commande");
            return;
        }
        if (data.isMuted() && EssConfig.MUTE_BLOCKED_COMMANDS.get().contains(root)) {
            event.setCanceled(true);
            String remaining = data.finMute > 0 ? Text.formatDuration(data.finMute - System.currentTimeMillis()) : Messages.text("permanent");
            Messages.send(p, "mute_actif", remaining);
        }
    }

    // ================================================================= mort / réapparition

    @SubscribeEvent
    public void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && EssConfig.BACK_ON_DEATH.get() && Perms.has(p, "essentials.back.ondeath")) {
            DataStore.get(p.getUUID()).dernierePosition = Loc.of(p);
        }
    }

    /** /tp et /teleport vanilla : enregistre la position de départ pour /back. */
    @SubscribeEvent
    public void onTeleportCommand(net.minecraftforge.event.entity.EntityTeleportEvent.TeleportCommand event) {
        if (event.getEntity() instanceof ServerPlayer p) DataStore.get(p.getUUID()).dernierePosition = Loc.of(p);
    }

    @SubscribeEvent
    public void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || event.isEndConquered()) return;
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

    // ================================================================= god

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onAttack(LivingAttackEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && DataStore.get(p.getUUID()).god
                && !event.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setCanceled(true);
        }
    }

    // ================================================================= prison / gel : interdictions

    private static boolean restricted(Object entity) {
        if (!(entity instanceof ServerPlayer p)) return false;
        PlayerData d = DataStore.get(p.getUUID());
        return d.isJailed() || d.gele;
    }

    @SubscribeEvent
    public void onBreak(BlockEvent.BreakEvent event) {
        if (restricted(event.getPlayer())) event.setCanceled(true);
    }

    @SubscribeEvent
    public void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (restricted(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public void onInteract(PlayerInteractEvent.RightClickBlock event) {
        if (!event.getLevel().isClientSide && restricted(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public void onInteractEntity(PlayerInteractEvent.EntityInteract event) {
        if (!event.getLevel().isClientSide && restricted(event.getEntity())) event.setCanceled(true);
    }

    // ================================================================= vanish (suivi des entités)

    @SubscribeEvent
    public void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer target && event.getEntity() instanceof ServerPlayer viewer
                && Vanish.isVanished(target) && !Vanish.canSee(viewer, target)) {
            Vanish.hideFrom(target, viewer);
        }
    }

    // ================================================================= ticks

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p)) return;
        PlayerData data = DataStore.get(p.getUUID());
        if (data.gele) {
            Vec3 at = frozenAt.computeIfAbsent(p.getUUID(), k -> p.position());
            if (p.position().distanceToSqr(at) > 0.01) {
                p.connection.teleport(at.x, at.y, at.z, p.getYRot(), p.getXRot());
            }
        } else {
            frozenAt.remove(p.getUUID());
        }
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        MinecraftServer server = event.getServer();
        Teleports.tick(server);
        if (++ticks % 20 != 0) return;

        Afk.tick(server);
        long now = System.currentTimeMillis();
        int radius = EssConfig.JAIL_RADIUS.get();
        for (ServerPlayer p : List.copyOf(server.getPlayerList().getPlayers())) {
            PlayerData data = DataStore.get(p.getUUID());
            if (data.god) {
                if (p.getFoodData().getFoodLevel() < 20) p.getFoodData().setFoodLevel(20);
            }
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
