package fr.lapapeterie.essentials.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.tree.CommandNode;
import fr.lapapeterie.essentials.config.EssConfig;
import fr.lapapeterie.essentials.perm.Perms;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.function.Predicate;

/** Enregistre toutes les commandes et protège les commandes vanilla par des permissions. */
public class CommandRegistry {

    /** Avant les autres mods : on mémorise les commandes vanilla. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void snapshotVanilla(RegisterCommandsEvent event) {
        Cmd.VANILLA.clear();
        Cmd.REGISTERED.clear();
        Cmd.COMMAND_PERMS.clear();
        Cmd.PRIMARY.clear();
        for (CommandNode<CommandSourceStack> node : event.getDispatcher().getRoot().getChildren()) {
            Cmd.VANILLA.add(node.getName());
        }
    }

    @SubscribeEvent
    public void register(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> d = event.getDispatcher();
        TeleportCommands.register(d);
        PlayerCommands.register(d);
        ChatCommands.register(d);
        ModerationCommands.register(d);
        RoleCommands.register(d);
    }

    /**
     * Après tout le monde : les commandes vanilla gardent leurs droits d'origine (les non-op gardent /help, /me,
     * /trigger...) et un rôle peut en plus en ouvrir une avec minecraft.command.&lt;nom&gt; (ex. /give).
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void protectVanilla(RegisterCommandsEvent event) {
        if (!EssConfig.VANILLA_PERMISSIONS.get()) return;
        for (String name : Cmd.VANILLA) {
            if (Cmd.REGISTERED.contains(name)) continue;
            CommandNode<CommandSourceStack> node = event.getDispatcher().getRoot().getChild(name);
            if (node == null) continue;
            Predicate<CommandSourceStack> original = node.getRequirement();
            String perm = "minecraft.command." + name;
            Cmd.setRequirement(node, s -> original.test(s) || (s.getEntity() instanceof ServerPlayer p && Perms.has(p, perm)));
        }
    }
}
