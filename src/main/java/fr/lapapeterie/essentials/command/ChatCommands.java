package fr.lapapeterie.essentials.command;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fr.lapapeterie.essentials.config.EssConfig;
import fr.lapapeterie.essentials.config.Messages;
import fr.lapapeterie.essentials.data.DataStore;
import fr.lapapeterie.essentials.data.PlayerData;
import fr.lapapeterie.essentials.perm.Perms;
import fr.lapapeterie.essentials.service.Afk;
import fr.lapapeterie.essentials.service.Vanish;
import fr.lapapeterie.essentials.util.Text;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.text.SimpleDateFormat;
import java.util.*;

/** /msg /r /mail /broadcast /nick /realname /afk /ignore /motd /rules /helpop */
public final class ChatCommands {
    /** Dernier interlocuteur de chaque joueur (pour /r). La console est représentée par CONSOLE. */
    private static final Map<UUID, UUID> REPLY = new HashMap<>();
    private static final UUID CONSOLE = new UUID(0, 0);

    private ChatCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        Cmd.register(d, "msg", b -> b.then(Cmd.playerArg("joueur")
                .then(Commands.argument("message", StringArgumentType.greedyString())
                        .executes(ctx -> msg(ctx.getSource(), Cmd.player(ctx, "joueur"), StringArgumentType.getString(ctx, "message"))))),
                "tell", "w", "m", "t", "pm", "whisper");

        Cmd.register(d, "r", b -> b.then(Commands.argument("message", StringArgumentType.greedyString()).executes(ctx -> {
            CommandSourceStack s = ctx.getSource();
            UUID me = s.getEntity() instanceof ServerPlayer p ? p.getUUID() : CONSOLE;
            UUID other = REPLY.get(me);
            if (other == null) throw Cmd.fail("r_personne");
            String message = StringArgumentType.getString(ctx, "message");
            if (other.equals(CONSOLE)) {
                return msgToConsole(s, message);
            }
            ServerPlayer target = s.getServer().getPlayerList().getPlayer(other);
            if (target == null || !Vanish.canSee(s, target)) throw Cmd.fail("r_parti");
            return msg(s, target, message);
        })), "reply");

        Cmd.register(d, "mail", b -> b
                .executes(ctx -> mailRead(Cmd.self(ctx)))
                .then(Commands.literal("read").executes(ctx -> mailRead(Cmd.self(ctx))))
                .then(Commands.literal("clear").executes(ctx -> {
                    ServerPlayer p = Cmd.self(ctx);
                    DataStore.get(p.getUUID()).mails.clear();
                    DataStore.save(p.getUUID());
                    Messages.send(p, "mail_vide");
                    return 1;
                }))
                .then(Commands.literal("send").then(Cmd.profileArg("joueur")
                        .then(Commands.argument("message", StringArgumentType.greedyString()).executes(ctx -> {
                            GameProfile to = Cmd.profile(ctx, "joueur");
                            if (!DataStore.exists(to.getId())) throw Cmd.fail("joueur_jamais_venu", to.getName());
                            String from = ctx.getSource().getTextName();
                            PlayerData target = DataStore.get(to.getId());
                            if (ctx.getSource().getEntity() instanceof ServerPlayer sp && target.ignores.contains(sp.getUUID().toString())) {
                                Messages.send(ctx.getSource(), "mail_envoye", to.getName());
                                return 1;
                            }
                            target.mails.add(new PlayerData.Mail(from, StringArgumentType.getString(ctx, "message")));
                            DataStore.save(to.getId());
                            Messages.send(ctx.getSource(), "mail_envoye", to.getName());
                            ServerPlayer online = ctx.getSource().getServer().getPlayerList().getPlayer(to.getId());
                            if (online != null) Messages.send(online, "mail_nouveau", target.unreadMails());
                            return 1;
                        }))))
                .then(Commands.literal("sendall").requires(s -> Perms.has(s, "essentials.mail.sendall"))
                        .then(Commands.argument("message", StringArgumentType.greedyString()).executes(ctx -> {
                            String from = ctx.getSource().getTextName();
                            String message = StringArgumentType.getString(ctx, "message");
                            int n = 0;
                            for (ServerPlayer p : ctx.getSource().getServer().getPlayerList().getPlayers()) {
                                DataStore.get(p.getUUID()).mails.add(new PlayerData.Mail(from, message));
                                DataStore.save(p.getUUID());
                                Messages.send(p, "mail_nouveau", DataStore.get(p.getUUID()).unreadMails());
                                n++;
                            }
                            Messages.send(ctx.getSource(), "mail_envoye_tous", n);
                            return n;
                        }))));

        Cmd.register(d, "broadcast", b -> b.then(Commands.argument("message", StringArgumentType.greedyString()).executes(ctx -> {
            Messages.broadcastRaw(ctx.getSource().getServer(),
                    Messages.text("broadcast_format") + Text.colorize(StringArgumentType.getString(ctx, "message")));
            return 1;
        })), "bc", "bcast", "announce");

        // ------------------------------------------------------------ surnoms
        // « /nick <surnom> » ou « /nick <joueur> <surnom> » (essentials.nick.others). Les couleurs & sont acceptées.
        Cmd.register(d, "nick", b -> b
                .then(Commands.argument("surnom", StringArgumentType.greedyString())
                        .suggests((ctx, sb) -> Perms.has(ctx.getSource(), "essentials.nick.others")
                                ? net.minecraft.commands.SharedSuggestionProvider.suggest(Cmd.visibleNames(ctx.getSource()), sb)
                                : sb.buildFuture())
                        .executes(ctx -> {
                            String[] parts = StringArgumentType.getString(ctx, "surnom").trim().split("\\s+");
                            if (parts.length == 2 && Perms.has(ctx.getSource(), "essentials.nick.others")) {
                                ServerPlayer target = Cmd.findOnline(ctx.getSource(), parts[0]);
                                if (target == null) throw Cmd.fail("joueur_introuvable", parts[0]);
                                return nick(ctx.getSource(), target, parts[1]);
                            }
                            if (parts.length != 1) throw Cmd.fail("nick_invalide", EssConfig.NICK_MAX_LENGTH.get());
                            return nick(ctx.getSource(), Cmd.self(ctx), parts[0]);
                        })), "nickname");

        Cmd.register(d, "realname", b -> b.then(Commands.argument("surnom", StringArgumentType.word()).executes(ctx -> {
            String search = StringArgumentType.getString(ctx, "surnom");
            int n = 0;
            for (ServerPlayer p : ctx.getSource().getServer().getPlayerList().getPlayers()) {
                String nick = DataStore.get(p.getUUID()).surnom;
                if (nick != null && Text.strip(nick).toLowerCase(Locale.ROOT).contains(search.toLowerCase(Locale.ROOT))
                        && Vanish.canSee(ctx.getSource(), p)) {
                    Messages.send(ctx.getSource(), "realname", Text.colorize(nick), p.getGameProfile().getName());
                    n++;
                }
            }
            if (n == 0) throw Cmd.fail("realname_aucun", search);
            return n;
        })));

        // ------------------------------------------------------------ divers
        Cmd.register(d, "afk", b -> b
                .executes(ctx -> {
                    ServerPlayer p = Cmd.self(ctx);
                    Afk.set(p, !Afk.isAfk(p));
                    return 1;
                })
                .then(Cmd.playerArg("joueur").requires(s -> Perms.has(s, "essentials.afk.others")).executes(ctx -> {
                    ServerPlayer p = Cmd.player(ctx, "joueur");
                    Afk.set(p, !Afk.isAfk(p));
                    return 1;
                })), "away");

        Cmd.register(d, "ignore", b -> b
                .executes(ctx -> {
                    ServerPlayer p = Cmd.self(ctx);
                    Set<String> ignores = DataStore.get(p.getUUID()).ignores;
                    if (ignores.isEmpty()) Messages.send(p, "ignore_aucun");
                    else {
                        List<String> names = new ArrayList<>();
                        for (String id : ignores) {
                            names.add(p.server.getProfileCache() == null ? id
                                    : p.server.getProfileCache().get(UUID.fromString(id)).map(GameProfile::getName).orElse(id));
                        }
                        Messages.send(p, "ignore_liste", String.join(", ", names));
                    }
                    return 1;
                })
                .then(Cmd.profileArg("joueur").executes(ctx -> {
                    ServerPlayer p = Cmd.self(ctx);
                    GameProfile target = Cmd.profile(ctx, "joueur");
                    if (target.getId().equals(p.getUUID())) throw Cmd.fail("ignore_soi_meme");
                    Set<String> ignores = DataStore.get(p.getUUID()).ignores;
                    String id = target.getId().toString();
                    if (ignores.remove(id)) {
                        Messages.send(p, "ignore_off", target.getName());
                    } else {
                        if (Perms.has(p.server, target.getId(), "essentials.ignore.exempt")) throw Cmd.fail("ignore_impossible", target.getName());
                        ignores.add(id);
                        Messages.send(p, "ignore_on", target.getName());
                    }
                    DataStore.save(p.getUUID());
                    return 1;
                })), "unignore");

        Cmd.register(d, "motd", b -> b.executes(ctx -> {
            sendMotd(ctx.getSource());
            return 1;
        }));

        Cmd.register(d, "rules", b -> b.executes(ctx -> {
            for (String line : EssConfig.RULES.get()) ctx.getSource().sendSystemMessage(Component.literal(Text.colorize(line)));
            return 1;
        }), "regles");

        Cmd.register(d, "helpop", b -> b.then(Commands.argument("message", StringArgumentType.greedyString()).executes(ctx -> {
            String text = Messages.text("helpop_format", ctx.getSource().getTextName()) + StringArgumentType.getString(ctx, "message");
            Component c = Component.literal(text);
            MinecraftServer server = ctx.getSource().getServer();
            server.sendSystemMessage(c);
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                if (Perms.has(p, "essentials.helpop.receive")) p.sendSystemMessage(c);
            }
            Messages.send(ctx.getSource(), "helpop_envoye");
            return 1;
        })), "ac", "amsg");
    }

    // ================================================================= messages privés

    public static int msg(CommandSourceStack source, ServerPlayer target, String message) throws CommandSyntaxException {
        MinecraftServer server = source.getServer();
        String fromName = source.getEntity() instanceof ServerPlayer sp ? Messages.name(sp) : source.getTextName();
        UUID fromId = source.getEntity() instanceof ServerPlayer sp ? sp.getUUID() : CONSOLE;
        if (fromId.equals(target.getUUID())) throw Cmd.fail("msg_soi_meme");
        if (source.getEntity() instanceof ServerPlayer sp && Perms.has(sp, "essentials.chat.color")) message = Text.colorize(message);

        source.sendSystemMessage(Messages.comp("msg_envoye", Messages.name(target), message));
        boolean ignored = DataStore.get(target.getUUID()).ignores.contains(fromId.toString());
        if (!ignored) {
            target.sendSystemMessage(Messages.comp("msg_recu", fromName, message));
            REPLY.put(target.getUUID(), fromId);
        }
        REPLY.put(fromId, target.getUUID());
        if (Afk.isAfk(target)) Messages.send(source, "msg_afk", Messages.name(target));

        Component spy = Messages.comp("socialspy_format", fromName, Messages.name(target), message);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p == target || p.getUUID().equals(fromId)) continue;
            if (DataStore.get(p.getUUID()).socialspy && Perms.has(p, "essentials.socialspy")) p.sendSystemMessage(spy);
        }
        return 1;
    }

    private static int msgToConsole(CommandSourceStack source, String message) {
        String from = source.getEntity() instanceof ServerPlayer sp ? Messages.name(sp) : source.getTextName();
        source.sendSystemMessage(Messages.comp("msg_envoye", "Console", message));
        source.getServer().sendSystemMessage(Messages.comp("msg_recu", from, message));
        if (source.getEntity() instanceof ServerPlayer sp) REPLY.put(CONSOLE, sp.getUUID());
        return 1;
    }

    public static void forget(UUID id) {
        REPLY.remove(id);
    }

    // ================================================================= mail

    private static int mailRead(ServerPlayer p) {
        PlayerData data = DataStore.get(p.getUUID());
        if (data.mails.isEmpty()) {
            Messages.send(p, "mail_aucun");
            return 0;
        }
        SimpleDateFormat fmt = new SimpleDateFormat("dd/MM HH:mm");
        Messages.send(p, "mail_entete", data.mails.size());
        for (PlayerData.Mail m : data.mails) {
            p.sendSystemMessage(Messages.comp("mail_ligne", fmt.format(new Date(m.date)), m.de, m.message));
            m.lu = true;
        }
        Messages.send(p, "mail_pied");
        DataStore.save(p.getUUID());
        return data.mails.size();
    }

    // ================================================================= nick

    private static int nick(CommandSourceStack source, ServerPlayer target, String nick) throws CommandSyntaxException {
        PlayerData data = DataStore.get(target.getUUID());
        if (nick.equalsIgnoreCase("off") || nick.equals(target.getGameProfile().getName())) {
            data.surnom = null;
            DataStore.save(target.getUUID());
            target.refreshDisplayName();
            target.refreshTabListName();
            PlayerCommandsHelper.confirm(source, target, "nick_retire", "nick_retire_autre");
            return 1;
        }
        boolean colors = Perms.has(source, "essentials.nick.color");
        String value = colors ? nick : Text.strip(nick);
        String plain = Text.strip(value);
        if (plain.isEmpty() || plain.length() > EssConfig.NICK_MAX_LENGTH.get() || !plain.matches("[A-Za-z0-9_\\-]+")) {
            throw Cmd.fail("nick_invalide", EssConfig.NICK_MAX_LENGTH.get());
        }
        for (ServerPlayer other : source.getServer().getPlayerList().getPlayers()) {
            if (other != target && (other.getGameProfile().getName().equalsIgnoreCase(plain)
                    || plain.equalsIgnoreCase(Text.strip(DataStore.get(other.getUUID()).surnom)))) {
                throw Cmd.fail("nick_pris", plain);
            }
        }
        data.surnom = value;
        DataStore.save(target.getUUID());
        target.refreshDisplayName();
        target.refreshTabListName();
        PlayerCommandsHelper.confirm(source, target, "nick_ok", "nick_autre", Text.colorize(value));
        return 1;
    }

    // ================================================================= motd

    public static void sendMotd(CommandSourceStack source) {
        MinecraftServer server = source.getServer();
        String name = source.getEntity() instanceof ServerPlayer p ? Messages.name(p) : source.getTextName();
        int online = (int) server.getPlayerList().getPlayers().stream().filter(p -> Vanish.canSee(source, p)).count();
        for (String line : EssConfig.MOTD.get()) {
            String l = Text.colorize(line).replace("{joueur}", name)
                    .replace("{connectes}", String.valueOf(online))
                    .replace("{max}", String.valueOf(server.getMaxPlayers()));
            source.sendSystemMessage(Component.literal(l));
        }
    }

    /** Petit utilitaire partagé (évite la dépendance circulaire avec PlayerCommands). */
    static final class PlayerCommandsHelper {
        static void confirm(CommandSourceStack source, ServerPlayer target, String selfKey, String otherKey, Object... args) {
            Messages.send(target, selfKey, args);
            if (!Cmd.isSelf(source, target)) {
                Object[] all = new Object[args.length + 1];
                all[0] = target.getGameProfile().getName();
                System.arraycopy(args, 0, all, 1, args.length);
                Messages.send(source, otherKey, all);
            }
        }
    }
}
