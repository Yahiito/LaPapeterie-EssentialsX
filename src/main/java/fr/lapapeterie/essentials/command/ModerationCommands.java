package fr.lapapeterie.essentials.command;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fr.lapapeterie.essentials.config.Messages;
import fr.lapapeterie.essentials.data.DataStore;
import fr.lapapeterie.essentials.data.Loc;
import fr.lapapeterie.essentials.data.PlayerData;
import fr.lapapeterie.essentials.perm.Perms;
import fr.lapapeterie.essentials.service.Teleports;
import fr.lapapeterie.essentials.util.Text;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.UserBanList;
import net.minecraft.server.players.UserBanListEntry;

import java.text.SimpleDateFormat;
import java.util.*;
import java.util.regex.Pattern;

/** /kick /kickall /ban /tempban /unban /mute /unmute /jail /unjail /setjail /deljail /jails /freeze /socialspy */
public final class ModerationCommands {
    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_\\-]{1,32}");

    private ModerationCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        // ------------------------------------------------------------ kick
        Cmd.register(d, "kick", b -> b.then(Cmd.playerArg("joueur")
                .executes(ctx -> kick(ctx, null))
                .then(Commands.argument("raison", StringArgumentType.greedyString())
                        .executes(ctx -> kick(ctx, StringArgumentType.getString(ctx, "raison"))))));

        Cmd.register(d, "kickall", b -> b
                .executes(ctx -> kickAll(ctx, null))
                .then(Commands.argument("raison", StringArgumentType.greedyString())
                        .executes(ctx -> kickAll(ctx, StringArgumentType.getString(ctx, "raison")))));

        // ------------------------------------------------------------ ban
        Cmd.register(d, "ban", b -> b.then(Cmd.profileArg("joueur")
                .executes(ctx -> ban(ctx, 0, null))
                .then(Commands.argument("raison", StringArgumentType.greedyString())
                        .executes(ctx -> ban(ctx, 0, StringArgumentType.getString(ctx, "raison"))))));

        Cmd.register(d, "tempban", b -> b.then(Cmd.profileArg("joueur")
                .then(Commands.argument("duree", StringArgumentType.word())
                        .executes(ctx -> ban(ctx, duration(ctx), null))
                        .then(Commands.argument("raison", StringArgumentType.greedyString())
                                .executes(ctx -> ban(ctx, duration(ctx), StringArgumentType.getString(ctx, "raison")))))));

        Cmd.register(d, "unban", b -> b.then(Commands.argument("joueur", StringArgumentType.word())
                .suggests((ctx, sb) -> SharedSuggestionProvider.suggest(ctx.getSource().getServer().getPlayerList().getBans().getUserList(), sb))
                .executes(ctx -> {
                    MinecraftServer server = ctx.getSource().getServer();
                    String name = StringArgumentType.getString(ctx, "joueur");
                    UserBanList bans = server.getPlayerList().getBans();
                    Optional<GameProfile> profile = server.getProfileCache() == null ? Optional.empty() : server.getProfileCache().get(name);
                    if (profile.isEmpty() || !bans.isBanned(profile.get())) throw Cmd.fail("unban_pas_banni", name);
                    bans.remove(profile.get());
                    Messages.notifyStaff(ctx.getSource(), "unban_ok", ctx.getSource().getTextName(), profile.get().getName());
                    return 1;
                })), "pardon");

        // ------------------------------------------------------------ mute
        Cmd.register(d, "mute", b -> b.then(Cmd.profileArg("joueur")
                .executes(ctx -> mute(ctx, -1, null))
                .then(Commands.argument("duree", StringArgumentType.word())
                        .executes(ctx -> mute(ctx, muteDuration(ctx), null))
                        .then(Commands.argument("raison", StringArgumentType.greedyString())
                                .executes(ctx -> mute(ctx, muteDuration(ctx), StringArgumentType.getString(ctx, "raison")))))), "silence");

        Cmd.register(d, "unmute", b -> b.then(Cmd.profileArg("joueur").executes(ctx -> {
            GameProfile profile = Cmd.profile(ctx, "joueur");
            PlayerData data = DataStore.get(profile.getId());
            if (!data.isMuted()) throw Cmd.fail("unmute_pas_muet", profile.getName());
            data.muet = false;
            data.finMute = 0;
            data.raisonMute = "";
            DataStore.save(profile.getId());
            ServerPlayer online = ctx.getSource().getServer().getPlayerList().getPlayer(profile.getId());
            if (online != null) Messages.send(online, "mute_leve");
            Messages.notifyStaff(ctx.getSource(), "unmute_ok", ctx.getSource().getTextName(), profile.getName());
            return 1;
        })));

        // ------------------------------------------------------------ prison
        Cmd.register(d, "setjail", b -> b.then(Commands.argument("nom", StringArgumentType.word()).executes(ctx -> {
            String name = StringArgumentType.getString(ctx, "nom");
            if (!NAME.matcher(name).matches()) throw Cmd.fail("nom_invalide");
            DataStore.jails().put(name.toLowerCase(Locale.ROOT), Loc.of(Cmd.self(ctx)));
            DataStore.saveJails();
            Messages.send(ctx.getSource(), "prison_creee", name);
            return 1;
        })), "createjail");

        Cmd.register(d, "deljail", b -> b.then(Commands.argument("nom", StringArgumentType.word())
                .suggests((ctx, sb) -> SharedSuggestionProvider.suggest(DataStore.jails().keySet(), sb))
                .executes(ctx -> {
                    String name = StringArgumentType.getString(ctx, "nom").toLowerCase(Locale.ROOT);
                    if (DataStore.jails().remove(name) == null) throw Cmd.fail("prison_introuvable", name);
                    DataStore.saveJails();
                    Messages.send(ctx.getSource(), "prison_supprimee", name);
                    return 1;
                })), "remjail", "rmjail");

        Cmd.register(d, "jails", b -> b.executes(ctx -> {
            if (DataStore.jails().isEmpty()) Messages.send(ctx.getSource(), "prison_aucune");
            else Messages.send(ctx.getSource(), "prisons_liste", String.join(", ", DataStore.jails().keySet()));
            return DataStore.jails().size();
        }));

        Cmd.register(d, "jail", b -> b.then(Cmd.profileArg("joueur")
                .then(Commands.argument("prison", StringArgumentType.word())
                        .suggests((ctx, sb) -> SharedSuggestionProvider.suggest(DataStore.jails().keySet(), sb))
                        .executes(ctx -> jail(ctx, 0))
                        .then(Commands.argument("duree", StringArgumentType.word())
                                .executes(ctx -> jail(ctx, duration(ctx)))))), "togglejail", "tjail");

        Cmd.register(d, "unjail", b -> b.then(Cmd.profileArg("joueur").executes(ctx -> {
            GameProfile profile = Cmd.profile(ctx, "joueur");
            PlayerData data = DataStore.get(profile.getId());
            if (!data.isJailed()) throw Cmd.fail("unjail_pas_prison", profile.getName());
            ServerPlayer online = ctx.getSource().getServer().getPlayerList().getPlayer(profile.getId());
            release(ctx.getSource().getServer(), profile.getId(), online);
            Messages.notifyStaff(ctx.getSource(), "unjail_ok", ctx.getSource().getTextName(), profile.getName());
            return 1;
        })));

        // ------------------------------------------------------------ freeze / socialspy
        Cmd.register(d, "freeze", b -> b.then(Cmd.playerArg("joueur").executes(ctx -> {
            ServerPlayer target = Cmd.player(ctx, "joueur");
            if (Perms.has(target, "essentials.freeze.exempt") && !Cmd.isSelf(ctx.getSource(), target)) throw Cmd.fail("exempte", Messages.name(target));
            PlayerData data = DataStore.get(target.getUUID());
            data.gele = !data.gele;
            DataStore.save(target.getUUID());
            Messages.send(target, data.gele ? "freeze_on" : "freeze_off");
            Messages.send(ctx.getSource(), data.gele ? "freeze_on_autre" : "freeze_off_autre", Messages.name(target));
            return 1;
        })), "gel");

        Cmd.register(d, "socialspy", b -> b.executes(ctx -> {
            ServerPlayer p = Cmd.self(ctx);
            PlayerData data = DataStore.get(p.getUUID());
            data.socialspy = !data.socialspy;
            DataStore.save(p.getUUID());
            Messages.send(p, data.socialspy ? "socialspy_on" : "socialspy_off");
            return 1;
        }));
    }

    // ================================================================= durées

    private static long duration(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        String s = StringArgumentType.getString(ctx, "duree");
        long d = Text.parseDuration(s);
        if (d <= 0) throw Cmd.fail("duree_invalide", s);
        return d;
    }

    /** « perm » = permanent (0). */
    private static long muteDuration(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        String s = StringArgumentType.getString(ctx, "duree");
        if (s.equalsIgnoreCase("perm") || s.equalsIgnoreCase("permanent")) return 0;
        return duration(ctx);
    }

    // ================================================================= kick / ban

    private static int kick(CommandContext<CommandSourceStack> ctx, String reason) throws CommandSyntaxException {
        ServerPlayer target = Cmd.player(ctx, "joueur");
        if (!Cmd.isSelf(ctx.getSource(), target) && Perms.has(target, "essentials.kick.exempt")) throw Cmd.fail("exempte", Messages.name(target));
        String r = reason == null ? Messages.text("kick_raison_defaut") : Text.colorize(reason);
        target.connection.disconnect(Component.literal(Messages.text("kick_ecran", r)));
        Messages.notifyStaff(ctx.getSource(), "kick_ok", ctx.getSource().getTextName(), target.getGameProfile().getName(), r);
        return 1;
    }

    private static int kickAll(CommandContext<CommandSourceStack> ctx, String reason) {
        String r = reason == null ? Messages.text("kick_raison_defaut") : Text.colorize(reason);
        int n = 0;
        for (ServerPlayer p : List.copyOf(ctx.getSource().getServer().getPlayerList().getPlayers())) {
            if (Cmd.isSelf(ctx.getSource(), p) || Perms.has(p, "essentials.kick.exempt")) continue;
            p.connection.disconnect(Component.literal(Messages.text("kick_ecran", r)));
            n++;
        }
        Messages.send(ctx.getSource(), "kickall_ok", n);
        return n;
    }

    /** millis = 0 → définitif. */
    private static int ban(CommandContext<CommandSourceStack> ctx, long millis, String reason) throws CommandSyntaxException {
        GameProfile profile = Cmd.profile(ctx, "joueur");
        MinecraftServer server = ctx.getSource().getServer();
        if (Perms.has(server, profile.getId(), "essentials.ban.exempt") && !(ctx.getSource().getEntity() instanceof ServerPlayer sp && sp.getUUID().equals(profile.getId()))) {
            throw Cmd.fail("exempte", profile.getName());
        }
        String r = reason == null ? Messages.text("ban_raison_defaut") : Text.colorize(reason);
        Date expires = millis > 0 ? new Date(System.currentTimeMillis() + millis) : null;
        server.getPlayerList().getBans().add(new UserBanListEntry(profile, new Date(), ctx.getSource().getTextName(), expires, r));
        ServerPlayer online = server.getPlayerList().getPlayer(profile.getId());
        if (online != null) {
            String screen = expires == null
                    ? Messages.text("ban_ecran", r)
                    : Messages.text("tempban_ecran", r, new SimpleDateFormat("dd/MM/yyyy HH:mm").format(expires));
            online.connection.disconnect(Component.literal(screen));
        }
        if (expires == null) Messages.notifyStaff(ctx.getSource(), "ban_ok", ctx.getSource().getTextName(), profile.getName(), r);
        else Messages.notifyStaff(ctx.getSource(), "tempban_ok", ctx.getSource().getTextName(), profile.getName(), Text.formatDuration(millis), r);
        return 1;
    }

    // ================================================================= mute

    /** millis : -1 = bascule (sans durée), 0 = permanent, &gt;0 = temporaire. */
    private static int mute(CommandContext<CommandSourceStack> ctx, long millis, String reason) throws CommandSyntaxException {
        GameProfile profile = Cmd.profile(ctx, "joueur");
        MinecraftServer server = ctx.getSource().getServer();
        if (!DataStore.exists(profile.getId())) throw Cmd.fail("joueur_jamais_venu", profile.getName());
        PlayerData data = DataStore.get(profile.getId());
        ServerPlayer online = server.getPlayerList().getPlayer(profile.getId());
        if (millis < 0 && data.isMuted()) {
            data.muet = false;
            data.finMute = 0;
            data.raisonMute = "";
            DataStore.save(profile.getId());
            if (online != null) Messages.send(online, "mute_leve");
            Messages.notifyStaff(ctx.getSource(), "unmute_ok", ctx.getSource().getTextName(), profile.getName());
            return 1;
        }
        if (Perms.has(server, profile.getId(), "essentials.mute.exempt")) throw Cmd.fail("exempte", profile.getName());
        data.muet = true;
        data.finMute = millis > 0 ? System.currentTimeMillis() + millis : 0;
        data.raisonMute = reason == null ? "" : Text.colorize(reason);
        DataStore.save(profile.getId());
        String time = millis > 0 ? Text.formatDuration(millis) : Messages.text("permanent");
        if (online != null) Messages.send(online, "mute_recu", time, data.raisonMute.isEmpty() ? "-" : data.raisonMute);
        Messages.notifyStaff(ctx.getSource(), "mute_ok", ctx.getSource().getTextName(), profile.getName(), time);
        return 1;
    }

    // ================================================================= prison

    private static int jail(CommandContext<CommandSourceStack> ctx, long millis) throws CommandSyntaxException {
        GameProfile profile = Cmd.profile(ctx, "joueur");
        MinecraftServer server = ctx.getSource().getServer();
        String jail = StringArgumentType.getString(ctx, "prison").toLowerCase(Locale.ROOT);
        Loc loc = DataStore.jails().get(jail);
        if (loc == null) throw Cmd.fail("prison_introuvable", jail);
        if (!DataStore.exists(profile.getId())) throw Cmd.fail("joueur_jamais_venu", profile.getName());
        if (Perms.has(server, profile.getId(), "essentials.jail.exempt")) throw Cmd.fail("exempte", profile.getName());
        PlayerData data = DataStore.get(profile.getId());
        data.prison = jail;
        data.finPrison = millis > 0 ? System.currentTimeMillis() + millis : 0;
        DataStore.save(profile.getId());
        ServerPlayer online = server.getPlayerList().getPlayer(profile.getId());
        String time = millis > 0 ? Text.formatDuration(millis) : Messages.text("permanent");
        if (online != null) {
            Teleports.cancel(online.getUUID());
            Teleports.now(online, loc);
            Messages.send(online, "prison_recu", time);
        }
        Messages.notifyStaff(ctx.getSource(), "jail_ok", ctx.getSource().getTextName(), profile.getName(), jail, time);
        return 1;
    }

    /** Libère un prisonnier et le renvoie au spawn s'il est connecté. */
    public static void release(MinecraftServer server, UUID id, ServerPlayer online) {
        PlayerData data = DataStore.get(id);
        data.prison = null;
        data.finPrison = 0;
        DataStore.save(id);
        if (online != null) {
            Loc spawn = DataStore.spawn();
            if (spawn != null) spawn.teleport(online);
            Messages.send(online, "prison_liberation");
        }
    }
}
