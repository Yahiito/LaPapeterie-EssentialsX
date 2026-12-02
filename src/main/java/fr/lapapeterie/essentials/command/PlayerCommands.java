package fr.lapapeterie.essentials.command;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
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
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

import java.text.SimpleDateFormat;
import java.util.*;

/** Commandes joueur / admin. */
public final class PlayerCommands {
    private static final List<String> MODES = List.of("survival", "creative", "adventure", "spectator",
            "survie", "creatif", "aventure", "spectateur", "0", "1", "2", "3", "s", "c", "a", "sp");

    private PlayerCommands() {}

    /** Ajoute « [joueur] » avec la permission essentials.&lt;nom&gt;.others. */
    private interface Action {
        int run(CommandSourceStack source, ServerPlayer target) throws CommandSyntaxException;
    }

    private static void selfOrOther(CommandDispatcher<CommandSourceStack> d, String name, Action action, String... aliases) {
        Cmd.register(d, name, b -> b
                .executes(ctx -> action.run(ctx.getSource(), Cmd.self(ctx)))
                .then(Cmd.playerArg("joueur").requires(s -> Perms.has(s, "essentials." + name + ".others"))
                        .executes(ctx -> action.run(ctx.getSource(), Cmd.player(ctx, "joueur")))), aliases);
    }

    private static void confirm(CommandSourceStack source, ServerPlayer target, String selfKey, String otherKey, Object... args) {
        Messages.send(target, selfKey, args);
        if (!Cmd.isSelf(source, target)) {
            Object[] all = new Object[args.length + 1];
            all[0] = Messages.name(target);
            System.arraycopy(args, 0, all, 1, args.length);
            Messages.send(source, otherKey, all);
        }
    }

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        selfOrOther(d, "heal", (s, t) -> {
            t.setHealth(t.getMaxHealth());
            t.getFoodData().setFoodLevel(20);
            t.getFoodData().setSaturation(20f);
            t.clearFire();
            t.removeAllEffects();
            confirm(s, t, "heal_ok", "heal_autre");
            return 1;
        });

        selfOrOther(d, "feed", (s, t) -> {
            t.getFoodData().setFoodLevel(20);
            t.getFoodData().setSaturation(20f);
            confirm(s, t, "feed_ok", "feed_autre");
            return 1;
        }, "eat");

        selfOrOther(d, "fly", (s, t) -> {
            boolean on = !t.getAbilities().mayfly;
            t.getAbilities().mayfly = on;
            if (!on) t.getAbilities().flying = false;
            t.onUpdateAbilities();
            confirm(s, t, on ? "fly_on" : "fly_off", on ? "fly_on_autre" : "fly_off_autre");
            return 1;
        });

        selfOrOther(d, "god", (s, t) -> {
            PlayerData data = DataStore.get(t.getUUID());
            data.god = !data.god;
            DataStore.save(t.getUUID());
            if (data.god) {
                t.setHealth(t.getMaxHealth());
                t.getFoodData().setFoodLevel(20);
            }
            confirm(s, t, data.god ? "god_on" : "god_off", data.god ? "god_on_autre" : "god_off_autre");
            return 1;
        }, "tgm", "godmode");

        // ------------------------------------------------------------ gamemode
        Cmd.register(d, "gamemode", b -> b
                .then(Commands.argument("mode", StringArgumentType.word())
                        .suggests((c, sb) -> SharedSuggestionProvider.suggest(MODES, sb))
                        .executes(ctx -> gamemode(ctx.getSource(), Cmd.self(ctx), parseMode(ctx)))
                        .then(Cmd.playerArg("joueur").requires(s -> Perms.has(s, "essentials.gamemode.others"))
                                .executes(ctx -> gamemode(ctx.getSource(), Cmd.player(ctx, "joueur"), parseMode(ctx))))), "gm");
        shortcutMode(d, "gms", GameType.SURVIVAL);
        shortcutMode(d, "gmc", GameType.CREATIVE);
        shortcutMode(d, "gma", GameType.ADVENTURE);
        shortcutMode(d, "gmsp", GameType.SPECTATOR);

        // ------------------------------------------------------------ speed
        Cmd.register(d, "speed", b -> b
                .then(Commands.argument("vitesse", FloatArgumentType.floatArg(0, 10))
                        .executes(ctx -> speed(ctx, Cmd.self(ctx), null)))
                .then(Commands.literal("fly").then(Commands.argument("vitesse", FloatArgumentType.floatArg(0, 10))
                        .executes(ctx -> speed(ctx, Cmd.self(ctx), true))
                        .then(Cmd.playerArg("joueur").requires(s -> Perms.has(s, "essentials.speed.others"))
                                .executes(ctx -> speed(ctx, Cmd.player(ctx, "joueur"), true)))))
                .then(Commands.literal("walk").then(Commands.argument("vitesse", FloatArgumentType.floatArg(0, 10))
                        .executes(ctx -> speed(ctx, Cmd.self(ctx), false))
                        .then(Cmd.playerArg("joueur").requires(s -> Perms.has(s, "essentials.speed.others"))
                                .executes(ctx -> speed(ctx, Cmd.player(ctx, "joueur"), false))))));

        // ------------------------------------------------------------ vanish
        selfOrOther(d, "vanish", (s, t) -> {
            boolean on = !Vanish.isVanished(t);
            Vanish.set(t, on);
            confirm(s, t, on ? "vanish_on" : "vanish_off", on ? "vanish_on_autre" : "vanish_off_autre");
            return 1;
        }, "v");

        // ------------------------------------------------------------ inventaires
        Cmd.register(d, "invsee", b -> b.then(Cmd.playerArg("joueur").executes(ctx -> {
            ServerPlayer p = Cmd.self(ctx);
            ServerPlayer target = Cmd.player(ctx, "joueur");
            if (target == p) throw Cmd.fail("invsee_soi_meme");
            boolean edit = Perms.has(p, "essentials.invsee.modify");
            p.openMenu(new SimpleMenuProvider((id, inv, pl) -> new InvseeMenu(id, inv, new InvseeContainer(target, edit), edit),
                    Component.literal(Messages.text("invsee_titre", target.getGameProfile().getName()))));
            return 1;
        })));

        Cmd.register(d, "enderchest", b -> b
                .executes(ctx -> enderchest(Cmd.self(ctx), Cmd.self(ctx)))
                .then(Cmd.playerArg("joueur").requires(s -> Perms.has(s, "essentials.enderchest.others"))
                        .executes(ctx -> enderchest(Cmd.self(ctx), Cmd.player(ctx, "joueur")))), "ec", "echest");

        Cmd.register(d, "workbench", b -> b.executes(ctx -> {
            ServerPlayer p = Cmd.self(ctx);
            p.openMenu(new SimpleMenuProvider((id, inv, pl) -> new PortableCraftingMenu(id, inv),
                    Component.translatable("container.crafting")));
            return 1;
        }), "wb", "craft");

        selfOrOther(d, "clearinventory", (s, t) -> {
            t.getInventory().clearContent();
            t.inventoryMenu.broadcastChanges();
            confirm(s, t, "ci_ok", "ci_autre");
            return 1;
        }, "ci", "clearinvent");

        // ------------------------------------------------------------ objets
        Cmd.register(d, "repair", b -> b
                .executes(ctx -> {
                    ServerPlayer p = Cmd.self(ctx);
                    ItemStack stack = p.getMainHandItem();
                    if (!stack.isDamageableItem()) throw Cmd.fail("repair_impossible");
                    stack.setDamageValue(0);
                    Messages.send(p, "repair_ok");
                    return 1;
                })
                .then(Commands.literal("all").requires(s -> Perms.has(s, "essentials.repair.all")).executes(ctx -> {
                    ServerPlayer p = Cmd.self(ctx);
                    int n = 0;
                    Inventory inv = p.getInventory();
                    for (int i = 0; i < inv.getContainerSize(); i++) {
                        ItemStack stack = inv.getItem(i);
                        if (stack.isDamageableItem() && stack.isDamaged()) {
                            stack.setDamageValue(0);
                            n++;
                        }
                    }
                    Messages.send(p, "repair_tout", n);
                    return n;
                })), "fix");

        Cmd.register(d, "hat", b -> b.executes(ctx -> {
            ServerPlayer p = Cmd.self(ctx);
            ItemStack hand = p.getMainHandItem();
            if (hand.isEmpty()) throw Cmd.fail("hat_vide");
            ItemStack head = p.getItemBySlot(EquipmentSlot.HEAD);
            p.setItemSlot(EquipmentSlot.HEAD, hand.copy());
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, head);
            Messages.send(p, "hat_ok");
            return 1;
        }), "head");

        Cmd.register(d, "more", b -> b.executes(ctx -> {
            ServerPlayer p = Cmd.self(ctx);
            ItemStack hand = p.getMainHandItem();
            if (hand.isEmpty()) throw Cmd.fail("more_vide");
            hand.setCount(hand.getMaxStackSize());
            Messages.send(p, "more_ok");
            return 1;
        }));

        // ------------------------------------------------------------ infos
        Cmd.register(d, "near", b -> b
                .executes(ctx -> near(Cmd.self(ctx), EssConfig.NEAR_RADIUS.get()))
                .then(Commands.argument("rayon", IntegerArgumentType.integer(1, 10000))
                        .executes(ctx -> near(Cmd.self(ctx), IntegerArgumentType.getInteger(ctx, "rayon")))), "nearby");

        Cmd.register(d, "list", b -> b.executes(ctx -> list(ctx.getSource())), "online", "who", "playerlist");

        Cmd.register(d, "seen", b -> b.then(Cmd.profileArg("joueur").executes(PlayerCommands::seen)));

        Cmd.register(d, "suicide", b -> b.executes(ctx -> {
            ServerPlayer p = Cmd.self(ctx);
            p.kill();
            Messages.broadcast(p.server, "suicide", Messages.name(p));
            return 1;
        }));

        // ------------------------------------------------------------ temps / météo
        Cmd.register(d, "day", b -> b.executes(ctx -> time(ctx, 1000)));
        Cmd.register(d, "night", b -> b.executes(ctx -> time(ctx, 13000)));
        Cmd.register(d, "sun", b -> b.executes(ctx -> {
            ctx.getSource().getLevel().setWeatherParameters(12000, 0, false, false);
            Messages.send(ctx.getSource(), "meteo_soleil");
            return 1;
        }));
        Cmd.register(d, "storm", b -> b.executes(ctx -> {
            ctx.getSource().getLevel().setWeatherParameters(0, 6000, true, true);
            Messages.send(ctx.getSource(), "meteo_orage");
            return 1;
        }), "thunder");
    }

    // ================================================================= gamemode

    private static GameType parseMode(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        String m = StringArgumentType.getString(ctx, "mode").toLowerCase(Locale.ROOT);
        return switch (m) {
            case "survival", "survie", "0", "s" -> GameType.SURVIVAL;
            case "creative", "creatif", "créatif", "1", "c" -> GameType.CREATIVE;
            case "adventure", "aventure", "2", "a" -> GameType.ADVENTURE;
            case "spectator", "spectateur", "3", "sp" -> GameType.SPECTATOR;
            default -> throw Cmd.fail("gamemode_invalide", m);
        };
    }

    private static void shortcutMode(CommandDispatcher<CommandSourceStack> d, String name, GameType mode) {
        Cmd.register(d, name, "essentials.gamemode", b -> b
                .executes(ctx -> gamemode(ctx.getSource(), Cmd.self(ctx), mode))
                .then(Cmd.playerArg("joueur").requires(s -> Perms.has(s, "essentials.gamemode.others"))
                        .executes(ctx -> gamemode(ctx.getSource(), Cmd.player(ctx, "joueur"), mode))));
    }

    private static int gamemode(CommandSourceStack source, ServerPlayer target, GameType mode) {
        target.setGameMode(mode);
        Component modeName = Component.translatable("gameMode." + mode.getName());
        confirm(source, target, "gamemode_ok", "gamemode_autre", modeName.getString());
        return 1;
    }

    // ================================================================= speed

    private static int speed(CommandContext<CommandSourceStack> ctx, ServerPlayer target, Boolean fly) {
        float v = FloatArgumentType.getFloat(ctx, "vitesse");
        boolean flying = fly != null ? fly : target.getAbilities().flying;
        if (flying) {
            float value = v <= 1 ? 0.05f * v : 0.05f + (v - 1) / 9f * (0.5f - 0.05f);
            target.getAbilities().setFlyingSpeed(value);
        } else {
            float value = v <= 1 ? 0.1f * v : 0.1f + (v - 1) / 9f * (0.5f - 0.1f);
            target.getAbilities().setWalkingSpeed(value);
            AttributeInstance attr = target.getAttribute(Attributes.MOVEMENT_SPEED);
            if (attr != null) attr.setBaseValue(value);
        }
        target.onUpdateAbilities();
        String type = Messages.text(flying ? "speed_vol" : "speed_marche");
        confirm(ctx.getSource(), target, "speed_ok", "speed_autre", type, v);
        return 1;
    }

    // ================================================================= menus

    private static int enderchest(ServerPlayer viewer, ServerPlayer target) {
        boolean edit = viewer == target || Perms.has(viewer, "essentials.enderchest.modify");
        Container chest = target.getEnderChestInventory();
        viewer.openMenu(new SimpleMenuProvider((id, inv, pl) -> new ReadOnlyChestMenu(MenuType.GENERIC_9x3, id, inv, chest, 3, edit),
                viewer == target ? Component.translatable("container.enderchest")
                        : Component.literal(Messages.text("enderchest_titre", target.getGameProfile().getName()))));
        return 1;
    }

    /** Coffre dont on peut interdire la modification. */
    static class ReadOnlyChestMenu extends ChestMenu {
        private final boolean edit;
        private final int topSize;

        ReadOnlyChestMenu(MenuType<?> type, int id, Inventory inv, Container container, int rows, boolean edit) {
            super(type, id, inv, container, rows);
            this.edit = edit;
            this.topSize = rows * 9;
        }

        @Override
        public void clicked(int slot, int button, ClickType type, Player player) {
            if (!edit && (type == ClickType.QUICK_MOVE || type == ClickType.SWAP || type == ClickType.PICKUP_ALL
                    || (slot >= 0 && slot < topSize))) {
                return;
            }
            super.clicked(slot, button, type, player);
        }

        @Override
        public boolean stillValid(Player player) {
            return true;
        }
    }

    static class InvseeMenu extends ReadOnlyChestMenu {
        InvseeMenu(int id, Inventory inv, InvseeContainer container, boolean edit) {
            super(MenuType.GENERIC_9x6, id, inv, container, 6, edit);
        }
    }

    /**
     * Vue de l'inventaire d'un joueur dans un coffre de 6 lignes :
     * lignes 1-3 = inventaire, ligne 4 = barre d'action, ligne 5 = armure + main secondaire.
     */
    static class InvseeContainer implements Container {
        private final ServerPlayer target;
        private final boolean edit;

        InvseeContainer(ServerPlayer target, boolean edit) {
            this.target = target;
            this.edit = edit;
        }

        private int map(int slot) {
            if (slot < 27) return slot + 9;
            if (slot < 36) return slot - 27;
            if (slot < 41) return slot;
            return -1;
        }

        @Override public int getContainerSize() { return 54; }
        @Override public boolean isEmpty() { return target.getInventory().isEmpty(); }

        @Override
        public ItemStack getItem(int slot) {
            int i = map(slot);
            return i < 0 ? ItemStack.EMPTY : target.getInventory().getItem(i);
        }

        @Override
        public ItemStack removeItem(int slot, int amount) {
            int i = map(slot);
            return i < 0 || !edit ? ItemStack.EMPTY : target.getInventory().removeItem(i, amount);
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            int i = map(slot);
            return i < 0 || !edit ? ItemStack.EMPTY : target.getInventory().removeItemNoUpdate(i);
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
            int i = map(slot);
            if (i >= 0 && edit) target.getInventory().setItem(i, stack);
        }

        @Override public boolean canPlaceItem(int slot, ItemStack stack) { return edit && map(slot) >= 0; }
        @Override public void setChanged() { target.getInventory().setChanged(); }
        @Override public boolean stillValid(Player player) { return !target.hasDisconnected(); }
        @Override public void clearContent() {}
    }

    /** Établi portable : rend les objets de la grille à la fermeture. */
    static class PortableCraftingMenu extends CraftingMenu {
        PortableCraftingMenu(int id, Inventory inv) {
            super(id, inv, ContainerLevelAccess.NULL);
        }

        @Override
        public boolean stillValid(Player player) {
            return true;
        }

        @Override
        public void removed(Player player) {
            for (int i = 1; i <= 9; i++) {
                ItemStack stack = getSlot(i).getItem();
                if (!stack.isEmpty()) {
                    player.getInventory().placeItemBackInInventory(stack.copy());
                    getSlot(i).set(ItemStack.EMPTY);
                }
            }
            super.removed(player);
        }
    }

    // ================================================================= infos

    private static int near(ServerPlayer p, int radius) {
        List<String> found = new ArrayList<>();
        for (ServerPlayer other : p.serverLevel().players()) {
            if (other == p || !Vanish.canSee(p, other)) continue;
            double dist = other.distanceTo(p);
            if (dist <= radius) found.add(Messages.name(other) + "§7 (" + (int) dist + "m)");
        }
        if (found.isEmpty()) Messages.send(p, "near_aucun", radius);
        else Messages.send(p, "near_liste", radius, String.join("§7, §f", found));
        return found.size();
    }

    private static int list(CommandSourceStack source) {
        List<String> names = new ArrayList<>();
        for (ServerPlayer p : source.getServer().getPlayerList().getPlayers()) {
            if (!Vanish.canSee(source, p)) continue;
            String n = Messages.name(p);
            if (Afk.isAfk(p)) n += Messages.text("tag_afk");
            if (Vanish.isVanished(p)) n += Messages.text("tag_vanish");
            names.add(n);
        }
        Messages.send(source, "list_entete", names.size(), source.getServer().getMaxPlayers());
        if (!names.isEmpty()) source.sendSystemMessage(Component.literal(String.join("§7, §f", names)));
        return names.size();
    }

    private static int seen(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        GameProfile profile = Cmd.profile(ctx, "joueur");
        CommandSourceStack s = ctx.getSource();
        if (!DataStore.exists(profile.getId())) throw Cmd.fail("joueur_jamais_venu", profile.getName());
        PlayerData data = DataStore.get(profile.getId());
        ServerPlayer online = s.getServer().getPlayerList().getPlayer(profile.getId());
        SimpleDateFormat fmt = new SimpleDateFormat("dd/MM/yyyy HH:mm");
        long now = System.currentTimeMillis();
        if (online != null && Vanish.canSee(s, online)) {
            Messages.send(s, "seen_en_ligne", profile.getName(), Text.formatDuration(now - data.derniereConnexion));
        } else {
            long last = Math.max(data.derniereDeconnexion, data.derniereConnexion);
            Messages.send(s, "seen_hors_ligne", profile.getName(), Text.formatDuration(now - last), fmt.format(new Date(last)));
        }
        if (data.premiereConnexion > 0) Messages.send(s, "seen_premiere", fmt.format(new Date(data.premiereConnexion)));
        if (Perms.has(s, "essentials.seen.ip") && !data.derniereIp.isEmpty()) Messages.send(s, "seen_ip", data.derniereIp);
        if (data.isMuted()) Messages.send(s, "seen_muet");
        if (data.isJailed()) Messages.send(s, "seen_prison", data.prison);
        if (s.getServer().getPlayerList().getBans().isBanned(profile)) Messages.send(s, "seen_banni");
        return 1;
    }

    private static int time(CommandContext<CommandSourceStack> ctx, long time) {
        ServerLevel level = ctx.getSource().getLevel();
        long target = level.getDayTime() / 24000L * 24000L + time;
        if (target < level.getDayTime()) target += 24000L;
        for (ServerLevel l : ctx.getSource().getServer().getAllLevels()) l.setDayTime(target);
        Messages.send(ctx.getSource(), time < 12000 ? "temps_jour" : "temps_nuit");
        return 1;
    }
}
