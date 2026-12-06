package fr.lapapeterie.essentials.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.tree.CommandNode;
import fr.lapapeterie.essentials.config.EssConfig;
import fr.lapapeterie.essentials.perm.Perms;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.function.Predicate;

/** Version Fabric de CommandRegistry (Forge) : mêmes trois étapes, ordonnées par phases d'événement. */
public final class FabricCommands {
    private static final ResourceLocation FIRST = new ResourceLocation("lapapeterie_essentials", "first");
    private static final ResourceLocation LAST = new ResourceLocation("lapapeterie_essentials", "last");

    private FabricCommands() {}

    public static void register() {
        var event = CommandRegistrationCallback.EVENT;
        event.addPhaseOrdering(FIRST, Event.DEFAULT_PHASE);
        event.addPhaseOrdering(Event.DEFAULT_PHASE, LAST);
        event.register(FIRST, (d, ctx, env) -> snapshotVanilla(d));
        event.register((d, ctx, env) -> {
            TeleportCommands.register(d);
            PlayerCommands.register(d);
            ChatCommands.register(d);
            ModerationCommands.register(d);
            RoleCommands.register(d);
        });
        event.register(LAST, (d, ctx, env) -> protectVanilla(d));
    }

    /** Avant les autres mods : on mémorise les commandes vanilla. */
    private static void snapshotVanilla(CommandDispatcher<CommandSourceStack> d) {
        Cmd.VANILLA.clear();
        Cmd.REGISTERED.clear();
        Cmd.COMMAND_PERMS.clear();
        Cmd.PRIMARY.clear();
        for (CommandNode<CommandSourceStack> node : d.getRoot().getChildren()) Cmd.VANILLA.add(node.getName());
    }

    /** Après tout le monde : droits vanilla d'origine + minecraft.command.&lt;nom&gt;. */
    private static void protectVanilla(CommandDispatcher<CommandSourceStack> d) {
        if (!EssConfig.VANILLA_PERMISSIONS.get()) return;
        for (String name : Cmd.VANILLA) {
            if (Cmd.REGISTERED.contains(name)) continue;
            CommandNode<CommandSourceStack> node = d.getRoot().getChild(name);
            if (node == null) continue;
            Predicate<CommandSourceStack> original = node.getRequirement();
            String perm = "minecraft.command." + name;
            Cmd.setRequirement(node, s -> original.test(s) || (s.getEntity() instanceof ServerPlayer p && Perms.has(p, perm)));
        }
    }
}
