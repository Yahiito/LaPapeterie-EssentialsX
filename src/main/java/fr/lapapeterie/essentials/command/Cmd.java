package fr.lapapeterie.essentials.command;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.tree.CommandNode;
import fr.lapapeterie.essentials.LaPapeterieEssentials;
import fr.lapapeterie.essentials.config.EssConfig;
import fr.lapapeterie.essentials.config.Messages;
import fr.lapapeterie.essentials.data.DataStore;
import fr.lapapeterie.essentials.perm.Perms;
import fr.lapapeterie.essentials.service.Vanish;
import fr.lapapeterie.essentials.util.Text;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.lang.reflect.Field;
import java.util.*;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** Outils communs aux commandes. */
public final class Cmd {
    /** Noms des commandes vanilla présentes avant l'enregistrement des mods. */
    static final Set<String> VANILLA = new HashSet<>();
    /** Noms (et alias) enregistrés par ce mod. */
    static final Set<String> REGISTERED = new HashSet<>();
    /** Nom ou alias de commande → permission (ex. gmc → essentials.gamemode). */
    static final Map<String, String> COMMAND_PERMS = new HashMap<>();
    /** Noms principaux des commandes du mod. */
    static final Set<String> PRIMARY = new TreeSet<>();

    private Cmd() {}

    public static boolean disabled(String name) {
        return EssConfig.DISABLED_COMMANDS.get().stream().anyMatch(s -> s.equalsIgnoreCase(name));
    }

    /**
     * Enregistre une commande (et ses alias) protégée par la permission {@code perm}.
     * Sans la permission, la commande n'est pas envoyée au joueur : elle n'apparaît pas dans
     * l'autocomplétion et répond « Unknown or incomplete command ».
     * Une commande vanilla du même nom est remplacée.
     */
    public static void register(CommandDispatcher<CommandSourceStack> d, String name, String perm,
                                Consumer<LiteralArgumentBuilder<CommandSourceStack>> body, String... aliases) {
        if (disabled(name)) return;
        List<String> names = new ArrayList<>();
        names.add(name);
        names.addAll(Arrays.asList(aliases));
        for (String n : names) {
            // Commande vanilla remplacée : ceux qui y avaient droit en vanilla (ex. /msg et /list pour tout le monde)
            // la gardent ; la permission du mod l'ouvre en plus aux autres.
            Predicate<CommandSourceStack> vanilla = s -> false;
            if (VANILLA.contains(n)) {
                CommandNode<CommandSourceStack> old = d.getRoot().getChild(n);
                if (old != null) vanilla = old.getRequirement();
                removeRoot(d, n);
            }
            Predicate<CommandSourceStack> vanillaReq = vanilla;
            LiteralArgumentBuilder<CommandSourceStack> b = Commands.literal(n)
                    .requires(s -> Perms.has(s, perm) || vanillaReq.test(s));
            body.accept(b);
            d.register(b);
            REGISTERED.add(n);
            COMMAND_PERMS.put(n, perm);
        }
        PRIMARY.add(name);
    }

    // ---------------------------------------------------------------- noms de commande ↔ permissions

    /**
     * « fly » → essentials.fly, « gmc » → essentials.gamemode, « give » → minecraft.command.give.
     * Une permission complète (avec un point, ou « * ») est gardée telle quelle. « -fly » → -essentials.fly.
     * @return null si la commande est inconnue.
     */
    public static String resolvePermission(String input) {
        String s = input.trim().toLowerCase(Locale.ROOT);
        if (s.startsWith("/")) s = s.substring(1);
        boolean negative = s.startsWith("-");
        if (negative) s = s.substring(1);
        if (s.startsWith("/")) s = s.substring(1);
        String node;
        if (s.isEmpty() || s.contains(" ")) return null;
        if (s.contains(".") || s.equals("*")) node = s;
        else if (COMMAND_PERMS.containsKey(s)) node = COMMAND_PERMS.get(s);
        else if (VANILLA.contains(s)) node = "minecraft.command." + s;
        else return null;
        return negative ? "-" + node : node;
    }

    /** Suggestions pour « permission add » : commandes du mod, puis commandes vanilla. */
    public static List<String> commandSuggestions() {
        List<String> out = new ArrayList<>(PRIMARY);
        VANILLA.stream().filter(v -> !REGISTERED.contains(v)).sorted().forEach(out::add);
        return out;
    }

    /** essentials.fly → fly ; minecraft.command.give → give ; le reste est inchangé. */
    public static String shortName(String node) {
        boolean negative = node.startsWith("-");
        String n = negative ? node.substring(1) : node;
        String out = n;
        if (n.startsWith("essentials.") && n.indexOf('.', 11) < 0 && PRIMARY.contains(n.substring(11))) out = n.substring(11);
        else if (n.startsWith("minecraft.command.") && n.indexOf('.', 18) < 0) out = n.substring(18);
        return negative ? "-" + out : out;
    }

    /** Commande « essentials.&lt;nom&gt; » */
    public static void register(CommandDispatcher<CommandSourceStack> d, String name,
                                Consumer<LiteralArgumentBuilder<CommandSourceStack>> body, String... aliases) {
        register(d, name, "essentials." + name, body, aliases);
    }

    // ---------------------------------------------------------------- arbre brigadier (réflexion)

    private static Field field(String name) throws NoSuchFieldException {
        Field f = CommandNode.class.getDeclaredField(name);
        f.setAccessible(true);
        return f;
    }

    static void removeRoot(CommandDispatcher<CommandSourceStack> d, String name) {
        try {
            for (String f : new String[]{"children", "literals", "arguments"}) {
                ((Map<?, ?>) field(f).get(d.getRoot())).remove(name);
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            LaPapeterieEssentials.LOGGER.warn("Impossible de remplacer la commande vanilla /{}", name, e);
        }
    }

    static void setRequirement(CommandNode<CommandSourceStack> node, Predicate<CommandSourceStack> requirement) {
        try {
            field("requirement").set(node, requirement);
        } catch (ReflectiveOperationException | RuntimeException e) {
            LaPapeterieEssentials.LOGGER.warn("Impossible de protéger la commande vanilla /{}", node.getName(), e);
        }
    }

    // ---------------------------------------------------------------- arguments joueur

    /** Argument « joueur connecté » ; l'autocomplétion ne propose pas les joueurs en vanish. */
    public static RequiredArgumentBuilder<CommandSourceStack, String> playerArg(String name) {
        return Commands.argument(name, StringArgumentType.word())
                .suggests((ctx, b) -> SharedSuggestionProvider.suggest(visibleNames(ctx.getSource()), b));
    }

    /** Argument « joueur » pouvant être hors ligne (déjà venu sur le serveur). */
    public static RequiredArgumentBuilder<CommandSourceStack, String> profileArg(String name) {
        return playerArg(name);
    }

    public static List<String> visibleNames(CommandSourceStack source) {
        List<String> out = new ArrayList<>();
        for (ServerPlayer p : source.getServer().getPlayerList().getPlayers()) {
            if (Vanish.canSee(source, p)) out.add(p.getGameProfile().getName());
        }
        return out;
    }

    public static ServerPlayer findOnline(CommandSourceStack source, String name) {
        for (ServerPlayer p : source.getServer().getPlayerList().getPlayers()) {
            if (!Vanish.canSee(source, p)) continue;
            if (p.getGameProfile().getName().equalsIgnoreCase(name)) return p;
        }
        for (ServerPlayer p : source.getServer().getPlayerList().getPlayers()) {
            if (!Vanish.canSee(source, p)) continue;
            String nick = DataStore.get(p.getUUID()).surnom;
            if (nick != null && Text.strip(nick).equalsIgnoreCase(name)) return p;
        }
        return null;
    }

    public static ServerPlayer player(CommandContext<CommandSourceStack> ctx, String arg) throws CommandSyntaxException {
        String name = StringArgumentType.getString(ctx, arg);
        ServerPlayer p = findOnline(ctx.getSource(), name);
        if (p == null) throw fail("joueur_introuvable", name);
        return p;
    }

    /** Joueur connecté ou hors ligne (via le cache des profils du serveur). */
    public static GameProfile profile(CommandContext<CommandSourceStack> ctx, String arg) throws CommandSyntaxException {
        String name = StringArgumentType.getString(ctx, arg);
        ServerPlayer online = findOnline(ctx.getSource(), name);
        if (online != null) return online.getGameProfile();
        MinecraftServer server = ctx.getSource().getServer();
        Optional<GameProfile> cached = server.getProfileCache() == null ? Optional.empty() : server.getProfileCache().get(name);
        if (cached.isPresent()) return cached.get();
        throw fail("joueur_jamais_venu", name);
    }

    public static CommandSyntaxException fail(String key, Object... args) {
        return new SimpleCommandExceptionType(Messages.comp(key, args)).create();
    }

    public static ServerPlayer self(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        return ctx.getSource().getPlayerOrException();
    }

    public static boolean isSelf(CommandSourceStack source, ServerPlayer target) {
        return source.getEntity() == target;
    }
}
