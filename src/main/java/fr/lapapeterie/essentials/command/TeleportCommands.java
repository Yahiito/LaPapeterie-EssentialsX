package fr.lapapeterie.essentials.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fr.lapapeterie.essentials.config.EssConfig;
import fr.lapapeterie.essentials.config.Messages;
import fr.lapapeterie.essentials.data.DataStore;
import fr.lapapeterie.essentials.data.Loc;
import fr.lapapeterie.essentials.data.PlayerData;
import fr.lapapeterie.essentials.perm.Perms;
import fr.lapapeterie.essentials.perm.Roles;
import fr.lapapeterie.essentials.service.Teleports;
import fr.lapapeterie.essentials.service.Tpa;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/** /home /sethome /delhome /warp /setwarp /delwarp /spawn /setspawn /back /tpa... /tp /tphere /tpall /rtp /top */
public final class TeleportCommands {
    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_\\-]{1,32}");

    private TeleportCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        // ------------------------------------------------------------ homes
        Cmd.register(d, "home", b -> b
                .executes(ctx -> home(ctx, null))
                .then(Commands.argument("nom", StringArgumentType.string())
                        .suggests((ctx, sb) -> SharedSuggestionProvider.suggest(homeSuggestions(ctx.getSource()), sb))
                        .executes(ctx -> home(ctx, StringArgumentType.getString(ctx, "nom")))));

        Cmd.register(d, "homes", "essentials.home", b -> b.executes(ctx -> {
            ServerPlayer p = Cmd.self(ctx);
            Map<String, Loc> homes = DataStore.get(p.getUUID()).homes;
            if (homes.isEmpty()) throw Cmd.fail("home_aucun");
            listHomes(p, homes);
            Messages.send(p, "homes_compte", homes.size(), maxHomes(p) == Integer.MAX_VALUE ? "∞" : maxHomes(p));
            return homes.size();
        }));

        Cmd.register(d, "sethome", b -> b
                .executes(ctx -> sethome(ctx, "home"))
                .then(Commands.argument("nom", StringArgumentType.word())
                        .executes(ctx -> sethome(ctx, StringArgumentType.getString(ctx, "nom")))), "createhome");

        Cmd.register(d, "delhome", b -> b
                .then(Commands.argument("nom", StringArgumentType.string())
                        .suggests((ctx, sb) -> SharedSuggestionProvider.suggest(homeSuggestions(ctx.getSource()), sb))
                        .executes(ctx -> delhome(ctx, StringArgumentType.getString(ctx, "nom")))), "remhome", "rmhome");

        // ------------------------------------------------------------ warps
        Cmd.register(d, "warp", b -> b
                .executes(TeleportCommands::listWarps)
                .then(Commands.argument("nom", StringArgumentType.word())
                        .suggests((ctx, sb) -> SharedSuggestionProvider.suggest(DataStore.warps().keySet(), sb))
                        .executes(ctx -> warp(ctx, Cmd.self(ctx)))
                        .then(Cmd.playerArg("joueur").requires(s -> Perms.has(s, "essentials.warp.others"))
                                .executes(ctx -> warp(ctx, Cmd.player(ctx, "joueur"))))), "warps");

        Cmd.register(d, "setwarp", b -> b
                .then(Commands.argument("nom", StringArgumentType.word()).executes(ctx -> {
                    String name = StringArgumentType.getString(ctx, "nom");
                    if (!NAME.matcher(name).matches()) throw Cmd.fail("nom_invalide");
                    DataStore.warps().put(name.toLowerCase(Locale.ROOT), Loc.of(Cmd.self(ctx)));
                    DataStore.saveWarps();
                    Messages.send(ctx.getSource(), "warp_cree", name);
                    return 1;
                })), "createwarp");

        Cmd.register(d, "delwarp", b -> b
                .then(Commands.argument("nom", StringArgumentType.word())
                        .suggests((ctx, sb) -> SharedSuggestionProvider.suggest(DataStore.warps().keySet(), sb))
                        .executes(ctx -> {
                            String name = StringArgumentType.getString(ctx, "nom").toLowerCase(Locale.ROOT);
                            if (DataStore.warps().remove(name) == null) throw Cmd.fail("warp_introuvable", name);
                            DataStore.saveWarps();
                            Messages.send(ctx.getSource(), "warp_supprime", name);
                            return 1;
                        })), "remwarp", "rmwarp");

        // ------------------------------------------------------------ spawn / back
        Cmd.register(d, "spawn", b -> b
                .executes(ctx -> spawn(ctx, Cmd.self(ctx)))
                .then(Cmd.playerArg("joueur").requires(s -> Perms.has(s, "essentials.spawn.others"))
                        .executes(ctx -> spawn(ctx, Cmd.player(ctx, "joueur")))));

        Cmd.register(d, "setspawn", b -> b.executes(ctx -> {
            ServerPlayer p = Cmd.self(ctx);
            DataStore.setSpawn(Loc.of(p));
            Messages.send(p, "spawn_defini");
            return 1;
        }));

        Cmd.register(d, "back", b -> b
                .executes(ctx -> back(ctx, Cmd.self(ctx)))
                .then(Cmd.playerArg("joueur").requires(s -> Perms.has(s, "essentials.back.others"))
                        .executes(ctx -> back(ctx, Cmd.player(ctx, "joueur")))), "return");

        // ------------------------------------------------------------ tpa
        Cmd.register(d, "tpa", b -> b.then(Cmd.playerArg("joueur").executes(ctx -> tpa(ctx, false))), "call", "tpask");
        Cmd.register(d, "tpahere", b -> b.then(Cmd.playerArg("joueur").executes(ctx -> tpa(ctx, true))));
        Cmd.register(d, "tpaccept", b -> b.executes(TeleportCommands::tpaccept), "tpyes");
        Cmd.register(d, "tpdeny", b -> b.executes(ctx -> {
            ServerPlayer p = Cmd.self(ctx);
            Tpa.Request r = Tpa.received(p.getUUID());
            if (r == null) throw Cmd.fail("tpa_aucune");
            Tpa.remove(p.getUUID());
            Messages.send(p, "tpa_refusee");
            ServerPlayer from = p.server.getPlayerList().getPlayer(r.from());
            if (from != null) Messages.send(from, "tpa_refusee_par", Messages.name(p));
            return 1;
        }), "tpno");
        Cmd.register(d, "tpacancel", b -> b.executes(ctx -> {
            int n = Tpa.cancelFrom(Cmd.self(ctx).getUUID());
            if (n == 0) throw Cmd.fail("tpa_aucune_envoyee");
            Messages.send(ctx.getSource(), "tpa_annulee");
            return n;
        }));
        Cmd.register(d, "tptoggle", b -> b.executes(ctx -> {
            ServerPlayer p = Cmd.self(ctx);
            PlayerData data = DataStore.get(p.getUUID());
            data.tpBloque = !data.tpBloque;
            DataStore.save(p.getUUID());
            Messages.send(p, data.tpBloque ? "tptoggle_off" : "tptoggle_on");
            return 1;
        }));

        // ------------------------------------------------------------ tp admin
        Cmd.register(d, "tp", b -> b
                .then(Cmd.playerArg("joueur")
                        .executes(ctx -> {
                            ServerPlayer p = Cmd.self(ctx);
                            ServerPlayer target = Cmd.player(ctx, "joueur");
                            Teleports.now(p, Loc.of(target));
                            Messages.send(p, "tp_vers", Messages.name(target));
                            return 1;
                        })
                        .then(Cmd.playerArg("cible").requires(s -> Perms.has(s, "essentials.tp.others"))
                                .executes(ctx -> {
                                    ServerPlayer who = Cmd.player(ctx, "joueur");
                                    ServerPlayer target = Cmd.player(ctx, "cible");
                                    Teleports.now(who, Loc.of(target));
                                    Messages.send(ctx.getSource(), "tp_autre", Messages.name(who), Messages.name(target));
                                    return 1;
                                })))
                .then(Commands.argument("position", Vec3Argument.vec3()).requires(s -> Perms.has(s, "essentials.tppos"))
                        .executes(ctx -> {
                            ServerPlayer p = Cmd.self(ctx);
                            Vec3 v = Vec3Argument.getVec3(ctx, "position");
                            Teleports.now(p, new Loc(p.level().dimension().location().toString(), v.x, v.y, v.z, p.getYRot(), p.getXRot()));
                            Messages.send(p, "tp_position", (int) v.x, (int) v.y, (int) v.z);
                            return 1;
                        })), "tpo");

        Cmd.register(d, "tphere", b -> b.then(Cmd.playerArg("joueur").executes(ctx -> {
            ServerPlayer p = Cmd.self(ctx);
            ServerPlayer target = Cmd.player(ctx, "joueur");
            Teleports.now(target, Loc.of(p));
            Messages.send(p, "tphere_ok", Messages.name(target));
            return 1;
        })), "s", "tpohere");

        Cmd.register(d, "tpall", b -> b.executes(ctx -> {
            ServerPlayer p = Cmd.self(ctx);
            int n = 0;
            for (ServerPlayer other : p.server.getPlayerList().getPlayers()) {
                if (other == p) continue;
                Teleports.now(other, Loc.of(p));
                Messages.send(other, "tpall_recu", Messages.name(p));
                n++;
            }
            Messages.send(p, "tpall_ok", n);
            return n;
        }));

        // ------------------------------------------------------------ rtp / top
        Cmd.register(d, "rtp", b -> b.executes(TeleportCommands::rtp), "tpr", "randomtp", "wild");

        Cmd.register(d, "top", b -> b.executes(ctx -> {
            ServerPlayer p = Cmd.self(ctx);
            ServerLevel level = p.serverLevel();
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, p.getBlockX(), p.getBlockZ());
            Teleports.now(p, new Loc(level.dimension().location().toString(), p.getBlockX() + 0.5, y, p.getBlockZ() + 0.5, p.getYRot(), p.getXRot()));
            Messages.send(p, "top_ok");
            return 1;
        }));
    }

    // ================================================================= homes

    private static java.util.Collection<String> homeSuggestions(CommandSourceStack s) {
        if (!(s.getEntity() instanceof ServerPlayer p)) return java.util.List.of();
        return DataStore.get(p.getUUID()).homes.keySet();
    }

    private static int home(CommandContext<CommandSourceStack> ctx, String name) throws CommandSyntaxException {
        ServerPlayer p = Cmd.self(ctx);
        PlayerData data = DataStore.get(p.getUUID());
        String owner = null;
        if (name != null && name.contains(":")) {
            if (!Perms.has(p, "essentials.home.others")) throw Cmd.fail("pas_permission");
            owner = name.substring(0, name.indexOf(':'));
            name = name.substring(name.indexOf(':') + 1);
            var profile = p.server.getProfileCache() == null ? java.util.Optional.<com.mojang.authlib.GameProfile>empty()
                    : p.server.getProfileCache().get(owner);
            if (profile.isEmpty()) throw Cmd.fail("joueur_jamais_venu", owner);
            data = DataStore.get(profile.get().getId());
            if (name.isEmpty()) {
                Messages.send(p, "homes_liste_de", owner, data.homes.isEmpty() ? "-" : String.join(", ", data.homes.keySet()));
                return 1;
            }
        }
        Map<String, Loc> homes = data.homes;
        if (name == null) {
            if (homes.isEmpty()) throw Cmd.fail("home_aucun");
            if (homes.size() == 1) name = homes.keySet().iterator().next();
            else if (homes.containsKey("home")) name = "home";
            else {
                listHomes(p, homes);
                return 1;
            }
        }
        Loc loc = homes.get(name.toLowerCase(Locale.ROOT));
        if (loc == null) {
            if (owner == null) listHomes(p, homes);
            throw Cmd.fail("home_introuvable", name);
        }
        String finalName = name;
        Teleports.request(p, loc);
        Messages.send(p, "home_tp", finalName);
        return 1;
    }

    private static void listHomes(ServerPlayer p, Map<String, Loc> homes) {
        MutableComponent line = Messages.comp("homes_liste").copy();
        boolean first = true;
        for (String h : homes.keySet()) {
            if (!first) line.append(Component.literal(", ").withStyle(ChatFormatting.GRAY));
            first = false;
            line.append(Component.literal(h).withStyle(s -> s.withColor(ChatFormatting.WHITE)
                    .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/home " + h))
                    .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal("/home " + h)))));
        }
        p.sendSystemMessage(line);
    }

    public static int maxHomes(ServerPlayer p) {
        if (Perms.has(p, "essentials.sethome.unlimited")) return Integer.MAX_VALUE;
        int fromRoles = Roles.maxNumeric(p.getUUID(), "essentials.sethome.max.");
        return Math.max(fromRoles, EssConfig.HOMES_MAX.get());
    }

    private static int sethome(CommandContext<CommandSourceStack> ctx, String name) throws CommandSyntaxException {
        ServerPlayer p = Cmd.self(ctx);
        if (!NAME.matcher(name).matches()) throw Cmd.fail("nom_invalide");
        String key = name.toLowerCase(Locale.ROOT);
        PlayerData data = DataStore.get(p.getUUID());
        int max = maxHomes(p);
        if (!data.homes.containsKey(key) && data.homes.size() >= max) {
            throw Cmd.fail("home_max", max == Integer.MAX_VALUE ? "∞" : max);
        }
        data.homes.put(key, Loc.of(p));
        DataStore.save(p.getUUID());
        Messages.send(p, "home_defini", key);
        return 1;
    }

    private static int delhome(CommandContext<CommandSourceStack> ctx, String name) throws CommandSyntaxException {
        ServerPlayer p = Cmd.self(ctx);
        PlayerData data = DataStore.get(p.getUUID());
        if (data.homes.remove(name.toLowerCase(Locale.ROOT)) == null) throw Cmd.fail("home_introuvable", name);
        DataStore.save(p.getUUID());
        Messages.send(p, "home_supprime", name);
        return 1;
    }

    // ================================================================= warps / spawn / back

    private static int listWarps(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack s = ctx.getSource();
        java.util.List<String> visible = DataStore.warps().keySet().stream()
                .filter(w -> !EssConfig.WARP_PER_PERMISSION.get() || Perms.has(s, "essentials.warps." + w)).toList();
        if (visible.isEmpty()) {
            Messages.send(s, "warp_aucun");
            return 0;
        }
        MutableComponent line = Messages.comp("warps_liste").copy();
        boolean first = true;
        for (String w : visible) {
            if (!first) line.append(Component.literal(", ").withStyle(ChatFormatting.GRAY));
            first = false;
            line.append(Component.literal(w).withStyle(st -> st.withColor(ChatFormatting.WHITE)
                    .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/warp " + w))));
        }
        s.sendSystemMessage(line);
        return visible.size();
    }

    private static int warp(CommandContext<CommandSourceStack> ctx, ServerPlayer target) throws CommandSyntaxException {
        String name = StringArgumentType.getString(ctx, "nom").toLowerCase(Locale.ROOT);
        Loc loc = DataStore.warps().get(name);
        if (loc == null) throw Cmd.fail("warp_introuvable", name);
        if (EssConfig.WARP_PER_PERMISSION.get() && !Perms.has(ctx.getSource(), "essentials.warps." + name)) {
            throw Cmd.fail("pas_permission");
        }
        if (Cmd.isSelf(ctx.getSource(), target)) {
            Teleports.request(target, loc);
        } else {
            Teleports.now(target, loc);
            Messages.send(ctx.getSource(), "warp_autre", Messages.name(target), name);
        }
        Messages.send(target, "warp_tp", name);
        return 1;
    }

    private static int spawn(CommandContext<CommandSourceStack> ctx, ServerPlayer target) throws CommandSyntaxException {
        Loc spawn = DataStore.spawn();
        if (spawn == null) {
            ServerLevel overworld = target.server.overworld();
            BlockPos pos = overworld.getSharedSpawnPos();
            spawn = new Loc(overworld.dimension().location().toString(), pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
        }
        if (Cmd.isSelf(ctx.getSource(), target)) {
            Teleports.request(target, spawn);
        } else {
            Teleports.now(target, spawn);
            Messages.send(ctx.getSource(), "spawn_autre", Messages.name(target));
        }
        Messages.send(target, "spawn_tp");
        return 1;
    }

    private static int back(CommandContext<CommandSourceStack> ctx, ServerPlayer target) throws CommandSyntaxException {
        Loc loc = DataStore.get(target.getUUID()).dernierePosition;
        if (loc == null) throw Cmd.fail("back_aucun");
        if (Cmd.isSelf(ctx.getSource(), target)) Teleports.request(target, loc);
        else Teleports.now(target, loc);
        Messages.send(target, "back_tp");
        return 1;
    }

    // ================================================================= tpa

    private static int tpa(CommandContext<CommandSourceStack> ctx, boolean here) throws CommandSyntaxException {
        ServerPlayer p = Cmd.self(ctx);
        ServerPlayer target = Cmd.player(ctx, "joueur");
        if (target == p) throw Cmd.fail("tpa_soi_meme");
        PlayerData targetData = DataStore.get(target.getUUID());
        if (targetData.tpBloque && !Perms.has(p, "essentials.tptoggle.override")) throw Cmd.fail("tpa_bloque", Messages.name(target));
        if (targetData.ignores.contains(p.getUUID().toString())) throw Cmd.fail("tpa_bloque", Messages.name(target));
        Tpa.add(new Tpa.Request(p.getUUID(), target.getUUID(), here, System.currentTimeMillis()));
        Messages.send(p, "tpa_envoyee", Messages.name(target), EssConfig.TPA_TIMEOUT.get());
        Messages.send(target, here ? "tpahere_recue" : "tpa_recue", Messages.name(p));
        target.sendSystemMessage(Component.empty()
                .append(Component.literal("[" + Messages.text("bouton_accepter") + "]").withStyle(s -> s.withColor(ChatFormatting.GREEN).withBold(true)
                        .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/tpaccept"))
                        .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal("/tpaccept")))))
                .append(Component.literal("  "))
                .append(Component.literal("[" + Messages.text("bouton_refuser") + "]").withStyle(s -> s.withColor(ChatFormatting.RED).withBold(true)
                        .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/tpdeny"))
                        .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal("/tpdeny"))))));
        return 1;
    }

    private static int tpaccept(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer p = Cmd.self(ctx);
        Tpa.Request r = Tpa.received(p.getUUID());
        if (r == null) throw Cmd.fail("tpa_aucune");
        Tpa.remove(p.getUUID());
        ServerPlayer from = p.server.getPlayerList().getPlayer(r.from());
        if (from == null) throw Cmd.fail("tpa_demandeur_parti");
        Messages.send(p, "tpa_acceptee");
        Messages.send(from, "tpa_acceptee_par", Messages.name(p));
        if (r.here()) {
            Loc dest = Loc.of(from);
            Teleports.request(p, () -> dest);
        } else {
            Teleports.request(from, () -> Loc.of(p));
        }
        return 1;
    }

    // ================================================================= rtp

    private static int rtp(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer p = Cmd.self(ctx);
        ServerLevel level = p.serverLevel();
        if (level.dimensionType().hasCeiling()) throw Cmd.fail("rtp_dimension");
        int min = EssConfig.RTP_MIN.get();
        int max = Math.max(min + 1, EssConfig.RTP_MAX.get());
        BlockPos center = level.getSharedSpawnPos();
        RandomSource random = level.getRandom();
        for (int attempt = 0; attempt < 16; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double dist = min + random.nextDouble() * (max - min);
            int x = center.getX() + (int) (Math.cos(angle) * dist);
            int z = center.getZ() + (int) (Math.sin(angle) * dist);
            if (!level.getWorldBorder().isWithinBounds(new BlockPos(x, 0, z))) continue;
            level.getChunk(x >> 4, z >> 4);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
            if (y <= level.getMinBuildHeight() + 1) continue;
            BlockState ground = level.getBlockState(new BlockPos(x, y - 1, z));
            if (!ground.getFluidState().isEmpty() || ground.isAir()) continue;
            Loc loc = new Loc(level.dimension().location().toString(), x + 0.5, y, z + 0.5, p.getYRot(), p.getXRot());
            Teleports.request(p, loc);
            Messages.send(p, "rtp_ok", x, y, z);
            return 1;
        }
        throw Cmd.fail("rtp_echec");
    }
}
