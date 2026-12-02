package fr.lapapeterie.essentials.command;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fr.lapapeterie.essentials.LaPapeterieEssentials;
import fr.lapapeterie.essentials.config.Messages;
import fr.lapapeterie.essentials.perm.Perms;
import fr.lapapeterie.essentials.perm.Roles;
import fr.lapapeterie.essentials.util.Text;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.fml.ModList;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** /role (gestion des rôles et permissions) et /essentials (reload, version). */
public final class RoleCommands {
    private static final Pattern ROLE_NAME = Pattern.compile("[a-z0-9_\\-]{1,32}");

    private RoleCommands() {}

    private static RequiredArgumentBuilder<CommandSourceStack, String> roleArg() {
        return Commands.argument("role", StringArgumentType.word())
                .suggests((ctx, sb) -> SharedSuggestionProvider.suggest(Roles.all().keySet(), sb));
    }

    private static Roles.Role role(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        String name = StringArgumentType.getString(ctx, "role");
        Roles.Role r = Roles.get(name);
        if (r == null) throw Cmd.fail("role_introuvable", name);
        return r;
    }

    private static String roleName(CommandContext<CommandSourceStack> ctx) {
        return StringArgumentType.getString(ctx, "role").toLowerCase(Locale.ROOT);
    }

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        Cmd.register(d, "role", b -> b
                .then(Commands.literal("list").executes(ctx -> {
                    Messages.send(ctx.getSource(), "role_liste_entete");
                    Roles.all().forEach((name, r) -> Messages.send(ctx.getSource(), "role_liste_ligne",
                            name, r.priorite, Text.colorize(r.prefixe), r.permissions.size()));
                    return Roles.all().size();
                }))
                .then(Commands.literal("info").then(roleArg().executes(ctx -> {
                    Roles.Role r = role(ctx);
                    CommandSourceStack s = ctx.getSource();
                    Messages.send(s, "role_info_entete", roleName(ctx));
                    Messages.send(s, "role_info_detail", r.priorite, Text.colorize(r.prefixe) + "§r", Text.colorize(r.suffixe) + "§r",
                            r.heritage.isEmpty() ? "-" : String.join(", ", r.heritage));
                    Messages.send(s, "role_info_perms", r.permissions.isEmpty() ? "-" : String.join("§7, §f", r.permissions));
                    return 1;
                })))
                .then(Commands.literal("create").then(Commands.argument("role", StringArgumentType.word()).executes(ctx -> {
                    String name = roleName(ctx);
                    if (!ROLE_NAME.matcher(name).matches()) throw Cmd.fail("nom_invalide");
                    if (!Roles.create(name)) throw Cmd.fail("role_existe", name);
                    Messages.send(ctx.getSource(), "role_cree", name);
                    return 1;
                })))
                .then(Commands.literal("delete").then(roleArg().executes(ctx -> {
                    String name = roleName(ctx);
                    if (name.equals(Roles.DEFAULT)) throw Cmd.fail("role_default_protege");
                    if (!Roles.delete(name)) throw Cmd.fail("role_introuvable", name);
                    Perms.refreshAll(ctx.getSource().getServer());
                    Messages.send(ctx.getSource(), "role_supprime", name);
                    return 1;
                })))
                .then(Commands.literal("addperm").then(roleArg().then(Commands.argument("permission", StringArgumentType.greedyString())
                        .executes(ctx -> {
                            Roles.Role r = role(ctx);
                            String perm = StringArgumentType.getString(ctx, "permission").trim().toLowerCase(Locale.ROOT);
                            if (perm.isEmpty() || perm.contains(" ")) throw Cmd.fail("permission_invalide");
                            if (r.permissions.contains(perm)) throw Cmd.fail("role_perm_deja", roleName(ctx), perm);
                            r.permissions.add(perm);
                            Roles.changed();
                            Perms.refreshAll(ctx.getSource().getServer());
                            Messages.send(ctx.getSource(), "role_perm_ajoutee", perm, roleName(ctx));
                            return 1;
                        }))))
                .then(Commands.literal("removeperm").then(roleArg().then(Commands.argument("permission", StringArgumentType.greedyString())
                        .suggests((ctx, sb) -> {
                            Roles.Role r = Roles.get(StringArgumentType.getString(ctx, "role"));
                            return SharedSuggestionProvider.suggest(r == null ? List.of() : r.permissions, sb);
                        })
                        .executes(ctx -> {
                            Roles.Role r = role(ctx);
                            String perm = StringArgumentType.getString(ctx, "permission").trim().toLowerCase(Locale.ROOT);
                            if (!r.permissions.remove(perm)) throw Cmd.fail("role_perm_absente", roleName(ctx), perm);
                            Roles.changed();
                            Perms.refreshAll(ctx.getSource().getServer());
                            Messages.send(ctx.getSource(), "role_perm_retiree", perm, roleName(ctx));
                            return 1;
                        }))))
                .then(Commands.literal("prefix").then(roleArg().then(Commands.argument("texte", StringArgumentType.greedyString())
                        .executes(ctx -> {
                            Roles.Role r = role(ctx);
                            String t = StringArgumentType.getString(ctx, "texte");
                            r.prefixe = t.equalsIgnoreCase("off") ? "" : t.replace("\"", "");
                            Roles.changed();
                            Perms.refreshAll(ctx.getSource().getServer());
                            Messages.send(ctx.getSource(), "role_prefixe", roleName(ctx), Text.colorize(r.prefixe));
                            return 1;
                        }))))
                .then(Commands.literal("suffix").then(roleArg().then(Commands.argument("texte", StringArgumentType.greedyString())
                        .executes(ctx -> {
                            Roles.Role r = role(ctx);
                            String t = StringArgumentType.getString(ctx, "texte");
                            r.suffixe = t.equalsIgnoreCase("off") ? "" : t.replace("\"", "");
                            Roles.changed();
                            Perms.refreshAll(ctx.getSource().getServer());
                            Messages.send(ctx.getSource(), "role_suffixe", roleName(ctx), Text.colorize(r.suffixe));
                            return 1;
                        }))))
                .then(Commands.literal("priority").then(roleArg().then(Commands.argument("priorite", IntegerArgumentType.integer())
                        .executes(ctx -> {
                            Roles.Role r = role(ctx);
                            r.priorite = IntegerArgumentType.getInteger(ctx, "priorite");
                            Roles.changed();
                            Perms.refreshAll(ctx.getSource().getServer());
                            Messages.send(ctx.getSource(), "role_priorite", roleName(ctx), r.priorite);
                            return 1;
                        }))))
                .then(Commands.literal("parent")
                        .then(Commands.literal("add").then(roleArg().then(Commands.argument("parent", StringArgumentType.word())
                                .suggests((ctx, sb) -> SharedSuggestionProvider.suggest(Roles.all().keySet(), sb))
                                .executes(ctx -> {
                                    Roles.Role r = role(ctx);
                                    String parent = StringArgumentType.getString(ctx, "parent").toLowerCase(Locale.ROOT);
                                    if (Roles.get(parent) == null) throw Cmd.fail("role_introuvable", parent);
                                    if (parent.equals(roleName(ctx)) || r.heritage.contains(parent)) throw Cmd.fail("role_parent_invalide");
                                    r.heritage.add(parent);
                                    Roles.changed();
                                    Perms.refreshAll(ctx.getSource().getServer());
                                    Messages.send(ctx.getSource(), "role_parent_ajoute", roleName(ctx), parent);
                                    return 1;
                                }))))
                        .then(Commands.literal("remove").then(roleArg().then(Commands.argument("parent", StringArgumentType.word())
                                .executes(ctx -> {
                                    Roles.Role r = role(ctx);
                                    String parent = StringArgumentType.getString(ctx, "parent").toLowerCase(Locale.ROOT);
                                    if (!r.heritage.remove(parent)) throw Cmd.fail("role_parent_invalide");
                                    Roles.changed();
                                    Perms.refreshAll(ctx.getSource().getServer());
                                    Messages.send(ctx.getSource(), "role_parent_retire", roleName(ctx), parent);
                                    return 1;
                                })))))
                .then(Commands.literal("give").then(Cmd.profileArg("joueur").then(roleArg().executes(ctx -> {
                    GameProfile profile = Cmd.profile(ctx, "joueur");
                    String name = roleName(ctx);
                    if (Roles.get(name) == null) throw Cmd.fail("role_introuvable", name);
                    if (name.equals(Roles.DEFAULT)) throw Cmd.fail("role_default_protege");
                    if (!Roles.give(profile.getId(), profile.getName(), name)) throw Cmd.fail("role_deja", profile.getName(), name);
                    Perms.refresh(ctx.getSource().getServer(), profile.getId());
                    Messages.send(ctx.getSource(), "role_donne", name, profile.getName());
                    notifyTarget(ctx.getSource().getServer(), profile, "role_recu", name);
                    return 1;
                }))))
                .then(Commands.literal("take").then(Cmd.profileArg("joueur").then(roleArg().executes(ctx -> {
                    GameProfile profile = Cmd.profile(ctx, "joueur");
                    String name = roleName(ctx);
                    if (!Roles.take(profile.getId(), name)) throw Cmd.fail("role_pas", profile.getName(), name);
                    Perms.refresh(ctx.getSource().getServer(), profile.getId());
                    Messages.send(ctx.getSource(), "role_retire", name, profile.getName());
                    notifyTarget(ctx.getSource().getServer(), profile, "role_perdu", name);
                    return 1;
                }))))
                .then(Commands.literal("player").then(Cmd.profileArg("joueur").executes(ctx -> {
                    GameProfile profile = Cmd.profile(ctx, "joueur");
                    List<String> roles = Roles.rolesOf(profile.getId());
                    Messages.send(ctx.getSource(), "role_joueur", profile.getName(), roles.isEmpty() ? "-" : String.join(", ", roles));
                    return roles.size();
                })))
                .then(Commands.literal("check").then(Cmd.profileArg("joueur").then(Commands.argument("permission", StringArgumentType.word())
                        .executes(ctx -> {
                            GameProfile profile = Cmd.profile(ctx, "joueur");
                            String perm = StringArgumentType.getString(ctx, "permission");
                            boolean ok = Perms.has(ctx.getSource().getServer(), profile.getId(), perm);
                            Messages.send(ctx.getSource(), ok ? "role_check_oui" : "role_check_non", profile.getName(), perm);
                            return ok ? 1 : 0;
                        })))), "roles", "rank");

        Cmd.register(d, "essentials", b -> b
                .executes(ctx -> version(ctx.getSource()))
                .then(Commands.literal("version").executes(ctx -> version(ctx.getSource())))
                .then(Commands.literal("reload").executes(ctx -> {
                    MinecraftServer server = ctx.getSource().getServer();
                    Messages.load();
                    Roles.loadRoles();
                    Perms.refreshAll(server);
                    Messages.send(ctx.getSource(), "reload_ok");
                    return 1;
                })), "ess", "lpessentials");
    }

    private static void notifyTarget(MinecraftServer server, GameProfile profile, String key, Object... args) {
        var p = server.getPlayerList().getPlayer(profile.getId());
        if (p != null) Messages.send(p, key, args);
    }

    private static int version(CommandSourceStack s) {
        String v = ModList.get().getModContainerById(LaPapeterieEssentials.MODID)
                .map(c -> c.getModInfo().getVersion().toString()).orElse("?");
        Messages.send(s, "version", v);
        Messages.send(s, "credits");
        return 1;
    }
}
