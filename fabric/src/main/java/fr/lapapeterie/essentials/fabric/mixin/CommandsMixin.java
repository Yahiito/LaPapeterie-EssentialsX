package fr.lapapeterie.essentials.fabric.mixin;

import com.mojang.brigadier.ParseResults;
import fr.lapapeterie.essentials.fabric.FabricEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Commandes bloquées en prison / muet (CommandEvent côté Forge). */
@Mixin(Commands.class)
public abstract class CommandsMixin {
    @Inject(method = "performCommand", at = @At("HEAD"), cancellable = true)
    private void essentials$block(ParseResults<CommandSourceStack> parse, String command, CallbackInfoReturnable<Integer> cir) {
        if (parse.getContext().getSource().getEntity() instanceof ServerPlayer p && FabricEvents.blockCommand(p, command)) {
            cir.setReturnValue(0);
        }
    }
}
