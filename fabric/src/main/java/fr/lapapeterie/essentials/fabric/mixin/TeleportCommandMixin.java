package fr.lapapeterie.essentials.fabric.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import fr.lapapeterie.essentials.fabric.FabricEvents;
import net.minecraft.server.commands.TeleportCommand;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** /tp et /teleport vanilla : /back (EntityTeleportEvent.TeleportCommand côté Forge). */
@Mixin(TeleportCommand.class)
public abstract class TeleportCommandMixin {
    @Inject(method = "performTeleport", at = @At("HEAD"))
    private static void essentials$back(CallbackInfo ci, @Local(argsOnly = true) Entity target) {
        if (target instanceof ServerPlayer p) FabricEvents.onTeleportCommand(p);
    }
}
