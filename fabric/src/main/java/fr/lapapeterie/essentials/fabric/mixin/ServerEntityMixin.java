package fr.lapapeterie.essentials.fabric.mixin;

import fr.lapapeterie.essentials.fabric.FabricEvents;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Vanish : un joueur caché qui entre dans le champ d'un autre lui est retiré (PlayerEvent.StartTracking côté Forge). */
@Mixin(ServerEntity.class)
public abstract class ServerEntityMixin {
    @Shadow @Final private Entity entity;

    @Inject(method = "addPairing", at = @At("TAIL"))
    private void essentials$vanish(ServerPlayer viewer, CallbackInfo ci) {
        if (entity instanceof ServerPlayer target) FabricEvents.onStartTracking(target, viewer);
    }
}
